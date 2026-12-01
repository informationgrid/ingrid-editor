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
  model,
} from "@angular/core";
import { TranslocoService } from "@jsverse/transloco";
import { BehaviorSubject } from "rxjs";
import { DocumentListItemComponent } from "../../../../../../../shared/document-list-item/document-list-item.component";
import { DoctypeStore } from "../../../../../../../store/doctype/doctype.store";
import { DocumentAbstract } from "../../../../../../../store/document/document.model";

/** Dataset types, which are supported by the guided creation. */
const SUPPORTED_DATASET_TYPES = ["InGridGeoDataset"];

@Component({
  selector: "ige-dataset-type-step",
  templateUrl: "./dataset-type-step.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DocumentListItemComponent],
})
export class DatasetTypeStepComponent {
  private doctypeStore = inject(DoctypeStore);
  private translocoService = inject(TranslocoService);

  readonly datasetType = model.required<string | null>();

  readonly availableTypes = computed(() =>
    this.doctypeStore
      .dataDoctypes()
      .filter((doctype) => SUPPORTED_DATASET_TYPES.includes(doctype.id))
      .map(
        (doctype) =>
          ({
            id: doctype.id,
            title: this.translocoService.translate(`docType.${doctype.id}`),
            icon: doctype.iconClass,
            _type: doctype.id,
            _state: "P",
          }) as DocumentAbstract,
      )
      .sort((a, b) => a.title.localeCompare(b.title)),
  );

  readonly activeType = new BehaviorSubject<Partial<DocumentAbstract>>(null);

  constructor() {
    // keep the list in sync with the selected type and preselect the first one
    effect(() => {
      const types = this.availableTypes();
      const selected =
        types.find((type) => type.id === this.datasetType()) ?? types[0];
      this.activeType.next(selected ?? null);
      this.datasetType.set(selected?._type ?? null);
    });
  }
}
