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
  signal,
} from "@angular/core";
import { MatStep, MatStepContent, MatStepper } from "@angular/material/stepper";
import { MatButton } from "@angular/material/button";
import { DialogTemplateComponent } from "../../../../../shared/dialog-template/dialog-template.component";
import { StepByStepDirective } from "./step-by-step.directive";
import { DatasetTypeStepComponent } from "./steps/dataset-type-step/dataset-type-step.component";
import { SourcesStepComponent } from "./steps/sources-step/sources-step.component";
import { ProcessingStepComponent } from "./steps/processing-step/processing-step.component";
import { FinalStepComponent } from "./steps/final-step/final-step.component";

@Component({
  selector: "ige-guided-dataset-creation-dialog",
  templateUrl: "./guided-dataset-creation-dialog.component.html",
  styleUrl: "./guided-dataset-creation-dialog.component.scss",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DialogTemplateComponent,
    MatButton,
    MatStep,
    MatStepContent,
    MatStepper,
    StepByStepDirective,
    DatasetTypeStepComponent,
    SourcesStepComponent,
    ProcessingStepComponent,
    FinalStepComponent,
  ],
})
export class GuidedDatasetCreationDialogComponent {
  readonly datasetType = signal<string | null>(null);

  // the sources are only kept in memory until they are sent to the AI
  readonly files = signal<File[]>([]);
  readonly links = signal<string[]>([]);
  readonly sourcesValid = signal(false);

  /** Validity of each step before the final one, in the order of the steps. */
  readonly stepValidity = computed(() => [
    this.datasetType() !== null,
    this.sourcesValid(),
    // TODO: continue when the response of the AI has been received
    false,
  ]);
}
