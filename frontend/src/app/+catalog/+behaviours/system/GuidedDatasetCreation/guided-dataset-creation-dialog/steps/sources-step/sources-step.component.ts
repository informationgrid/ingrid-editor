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
  input,
  model,
  signal,
} from "@angular/core";
import { SizePipe } from "../../../../../../../directives/size.pipe";
import { TransfersWithErrorInfo } from "../../../../../../../shared/upload/TransferWithErrors";
import { UploadComponent } from "../../../../../../../shared/upload/upload.component";
import { LinkListComponent } from "./link-list/link-list.component";

/** Maximum size of all files together in bytes (10 MB). */
export const MAX_TOTAL_FILE_SIZE = 10 * 1024 * 1024;

import { SourcesError } from "../../sources-error";

import { TranslocoDirective } from "@jsverse/transloco";
@Component({
  selector: "ige-sources-step",
  templateUrl: "./sources-step.component.html",
  styleUrl: "./sources-step.component.scss",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [UploadComponent, LinkListComponent, SizePipe, TranslocoDirective],
})
export class SourcesStepComponent {
  readonly files = model.required<File[]>();
  readonly links = model.required<string[]>();
  readonly valid = model.required<boolean>();
  /** The error of the last request to create the dataset. */
  readonly error = input<SourcesError | null>(null);

  readonly maxTotalSize = MAX_TOTAL_FILE_SIZE;
  readonly hasPendingLink = signal(false);

  readonly totalSize = computed(() =>
    this.files().reduce((sum, file) => sum + file.size, 0),
  );
  readonly isTooLarge = computed(() => this.totalSize() > this.maxTotalSize);

  /** Files with the same name cannot be attached to the dataset, since they are stored by name. */
  readonly duplicateNames = computed(() => {
    const names = this.files().map((file) => file.name);
    return [...new Set(names.filter((name, i) => names.indexOf(name) !== i))];
  });

  constructor() {
    effect(() => {
      const hasSources = this.files().length > 0 || this.links().length > 0;
      this.valid.set(
        hasSources &&
          !this.isTooLarge() &&
          this.duplicateNames().length === 0 &&
          !this.hasPendingLink(),
      );
    });
  }

  updateFiles(chosenFiles: TransfersWithErrorInfo[]) {
    this.files.set(chosenFiles.map((item) => item.transfer.flowFile.file));
  }
}
