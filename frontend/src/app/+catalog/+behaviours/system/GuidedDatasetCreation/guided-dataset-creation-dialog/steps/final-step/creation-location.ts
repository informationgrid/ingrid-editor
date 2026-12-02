/*
 * ==================================================
 * Copyright (C) 2023-2026 wemove digital solutions GmbH
 * ==================================================
 * Licensed under the EUPL, Version 1.2 or – as soon they will be
 * approved by the European Commission - subsequent versions of the
 * EUPL (the "Licence");
 *
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy of the Licence at:
 *
 * https://joinup.ec.europa.eu/software/page/eupl
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Licence for the specific language governing permissions and
 * limitations under the Licence.
 */
import { ShortTreeNode } from "../../../../../../../+form/sidebars/tree/tree.types";
import { TreeNode } from "../../../../../../../store/tree/tree-node.model";

/** The folder in which the dataset is created. */
export interface CreationLocation {
  /** The path to the folder. An empty path means the root folder. */
  path: ShortTreeNode[];
  /** If the user is allowed to create a dataset in the folder. */
  canCreate: boolean;
}

type CannotAddBelow = (
  forAddress: boolean,
  node: TreeNode,
  docType: string,
) => boolean;

/**
 * Uses the same location as the dialog for new datasets (see CreateNodeComponent): the node
 * selected in the tree or the nearest node above it, below which the dataset can be added.
 */
export function getCreationLocation(
  selectedPath: ShortTreeNode[],
  entities: Record<number, any>,
  cannotAddBelow: CannotAddBelow,
  docType: string,
  hasWriteRootPermission: boolean,
): CreationLocation {
  const path = getPathAllowedToAdd(
    [...selectedPath],
    entities,
    cannotAddBelow,
    docType,
  );
  const folder = path.at(-1);
  const canCreate = folder
    ? folder.permission.canOnlyWriteSubtree || !folder.disabled
    : hasWriteRootPermission;

  return { path, canCreate };
}

function getPathAllowedToAdd(
  path: ShortTreeNode[],
  entities: Record<number, any>,
  cannotAddBelow: CannotAddBelow,
  docType: string,
): ShortTreeNode[] {
  const lastNode = path.pop();
  if (!lastNode) return [];

  const entity = entities[lastNode.id];
  // without read permission on the node, no permission can be given for the path
  if (!entity) return [];

  const isNotAllowed = cannotAddBelow(
    false,
    <TreeNode>{
      type: entity._type,
      hasWritePermission: entity.hasWritePermission,
      hasOnlySubtreeWritePermission: entity.hasOnlySubtreeWritePermission,
    },
    docType,
  );
  if (isNotAllowed) {
    return getPathAllowedToAdd(path, entities, cannotAddBelow, docType);
  }
  return [...path, lastNode];
}
