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
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  model,
} from "@angular/core";
import { UntypedFormGroup } from "@angular/forms";
import { FormlyForm, FormlyFormOptions } from "@ngx-formly/core";
import { TranslocoService } from "@jsverse/transloco";
import { startWith } from "rxjs";
import { CreationResult } from "../../../../../../../services/ai/ai.service";
import { ProfileService } from "../../../../../../../services/profile.service";
import { ConfigService } from "../../../../../../../services/config/config.service";
import { DocBehavioursService } from "../../../../../../../services/event/doc-behaviours.service";
import { GeneralStore } from "../../../../../../../store/general.store";
import { DocumentTreeStore } from "../../../../../../../store/tree/document-tree.store";
import { clone } from "../../../../../../../shared/utils";
import { createCreationForm } from "./creation-form";
import { getCreationLocation } from "./creation-location";

/** The data to create the dataset with. */
export interface Creation {
  data: Record<string, any>;
  /** The id of the folder, null for the root folder. */
  parent: number | null;
  pathIds: number[];
}

@Component({
  selector: "ige-final-step",
  templateUrl: "./final-step.component.html",
  styleUrl: "./final-step.component.scss",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormlyForm],
})
export class FinalStepComponent {
  private profileService = inject(ProfileService);
  private generalStore = inject(GeneralStore);
  private documentTreeStore = inject(DocumentTreeStore);
  private docBehaviours = inject(DocBehavioursService);
  private configService = inject(ConfigService);

  readonly datasetType = input.required<string>();
  readonly result = input<CreationResult | null>(null);
  /** If the dataset can be created with the current values and location. */
  readonly valid = model<boolean>(false);

  readonly rootName = inject(TranslocoService).translate("menu.form");

  /** A new form is created for each result. The values can be edited by users. */
  readonly creationForm = computed(() => {
    const result = this.result();
    const doctype = this.profileService.getDoctype(this.datasetType());
    if (!result || !doctype) return null;

    const { fields, model, hasAttributes } = createCreationForm(
      doctype,
      result.attributes ?? {},
    );
    const options: FormlyFormOptions = {
      // used by expressions of the fields, e.g. to check other values
      formState: { mainModel: model, disabled: false },
    };
    return {
      form: new UntypedFormGroup({}),
      fields,
      model,
      options,
      hasAttributes,
    };
  });

  readonly location = computed(() =>
    getCreationLocation(
      this.generalStore.breadcrumb.document(),
      this.documentTreeStore.entityMap(),
      this.docBehaviours.cannotAddDocumentBelow(),
      this.datasetType(),
      this.configService.hasWriteRootPermission(),
    ),
  );

  constructor() {
    effect((onCleanup) => {
      const current = this.creationForm();
      const canCreate = this.location().canCreate;
      // nothing can be transmitted without any attribute of the AI
      if (!current?.hasAttributes) {
        this.valid.set(false);
        return;
      }
      const subscription = current.form.statusChanges
        .pipe(startWith(current.form.status))
        .subscribe(() => this.valid.set(canCreate && current.form.valid));
      onCleanup(() => subscription.unsubscribe());
    });
  }

  /** Returns the edited values and the location for creating the dataset. */
  getCreation(): Creation | null {
    const current = this.creationForm();
    if (!current?.hasAttributes) return null;

    const path = this.location().path;
    return {
      data: clone(current.model),
      parent: path.at(-1)?.id ?? null,
      pathIds: path.map((node) => node.id),
    };
  }
}
