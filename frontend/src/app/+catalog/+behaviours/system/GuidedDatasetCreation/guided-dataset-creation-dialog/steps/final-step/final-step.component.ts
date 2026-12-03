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
import { of, startWith, switchMap, take } from "rxjs";
import { toObservable, toSignal } from "@angular/core/rxjs-interop";
import { CreationResult } from "../../../../../../../services/ai/ai.service";
import { ProfileService } from "../../../../../../../services/profile.service";
import { ConfigService } from "../../../../../../../services/config/config.service";
import { DocBehavioursService } from "../../../../../../../services/event/doc-behaviours.service";
import { GeneralStore } from "../../../../../../../store/general.store";
import { DocumentTreeStore } from "../../../../../../../store/tree/document-tree.store";
import { clone } from "../../../../../../../shared/utils";
import {
  CodelistService,
  SelectOptionUi,
} from "../../../../../../../services/codelist/codelist.service";
import {
  createCreationForm,
  FILE_REFERENCES_KEY,
  findFormatCodelistId,
} from "./creation-form";
import { getCreationLocation } from "./creation-location";

/** The data to create the dataset with. */
export interface Creation {
  /** The values of the dataset without the files, since they are not uploaded yet. */
  data: Record<string, any>;
  /** The entries of the field "fileReferences", which are added after uploading the files. */
  fileReferences: Record<string, any>[];
  /** The files referenced by the entries, which have to be uploaded. */
  files: File[];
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
  private codelistService = inject(CodelistService);

  readonly datasetType = input.required<string>();
  readonly result = input<CreationResult | null>(null);
  /** The files of the sources, which are attached to the dataset. */
  readonly files = input<File[]>([]);
  /** If the dataset can be created with the current values and location. */
  readonly valid = model<boolean>(false);

  readonly rootName = inject(TranslocoService).translate("menu.form");

  /**
   * Get the options for the format of files, in order to prefill the format field of a file.
   */
  private readonly formatCodelistId = computed(() => {
    const doctype = this.profileService.getDoctype(this.datasetType());
    return doctype ? findFormatCodelistId(doctype) : null;
  });
  private readonly formatOptions = toSignal(
    toObservable(this.formatCodelistId).pipe(
      switchMap((id) =>
        id
          ? this.codelistService.observe(id).pipe(take(1))
          : of<SelectOptionUi[]>([]),
      ),
    ),
    { initialValue: [] as SelectOptionUi[] },
  );

  /** A new form is created for each result. The values can be edited by users. */
  readonly creationForm = computed(() => {
    const result = this.result();
    const doctype = this.profileService.getDoctype(this.datasetType());
    if (!result || !doctype) return null;

    const { fields, model, hasAttributes } = createCreationForm(
      doctype,
      result.attributes ?? {},
      this.files(),
      this.formatOptions(),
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
    const { [FILE_REFERENCES_KEY]: fileReferences = [], ...data } = clone(
      current.model,
    );
    // only the files of the entries, which have not been removed
    const names = new Set(
      fileReferences
        .flatMap((entry: Record<string, any>) => Object.values(entry))
        .filter((value: any) => value?.asLink === false)
        .map((value: any) => value.uri),
    );
    return {
      data,
      fileReferences,
      files: this.files().filter((file) => names.has(file.name)),
      parent: path.at(-1)?.id ?? null,
      pathIds: path.map((node) => node.id),
    };
  }
}
