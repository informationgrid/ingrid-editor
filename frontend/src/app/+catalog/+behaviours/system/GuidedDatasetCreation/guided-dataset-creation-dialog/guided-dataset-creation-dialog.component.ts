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
  ErrorHandler,
  computed,
  DestroyRef,
  effect,
  inject,
  signal,
  untracked,
  viewChild,
} from "@angular/core";
import { firstValueFrom, Subscription } from "rxjs";
import { Router } from "@angular/router";
import {
  DocumentService,
  SaveOptions,
} from "../../../../../services/document/document.service";
import { ConfigService } from "../../../../../services/config/config.service";
import { MatDialogRef } from "@angular/material/dialog";
import {
  AiService,
  CreationResult,
} from "../../../../../services/ai/ai.service";
import { normalizeUrl } from "./steps/sources-step/link-list/link-list.component";
import { SourcesError, toSourcesError } from "./sources-error";
import { MatStep, MatStepContent, MatStepper } from "@angular/material/stepper";
import { MatButton } from "@angular/material/button";
import { DialogTemplateComponent } from "../../../../../shared/dialog-template/dialog-template.component";
import { StepByStepDirective } from "./step-by-step.directive";
import { DatasetTypeStepComponent } from "./steps/dataset-type-step/dataset-type-step.component";
import { SourcesStepComponent } from "./steps/sources-step/sources-step.component";
import { ProcessingStepComponent } from "./steps/processing-step/processing-step.component";
import {
  Creation,
  FinalStepComponent,
} from "./steps/final-step/final-step.component";
import { UploadService } from "../../../../../shared/upload/upload.service";
import { IgeError } from "../../../../../models/ige-error";
import { DocumentWithMetadata } from "../../../../../models/ige-document";
import { FILE_REFERENCES_KEY } from "./steps/final-step/creation-form";

// the indices of the steps in the template
const SOURCES_STEP = 1;
const PROCESSING_STEP = 2;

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
  private aiService = inject(AiService);
  private dialogRef = inject(MatDialogRef);
  private documentService = inject(DocumentService);
  private router = inject(Router);
  private errorHandler = inject(ErrorHandler);
  private uploadService = inject(UploadService);

  private readonly navigation = viewChild.required(StepByStepDirective);
  private readonly finalStep = viewChild(FinalStepComponent);
  private creation?: Subscription;

  readonly datasetType = signal<string | null>(null);

  // the sources are only kept in memory until they are sent to the AI
  readonly files = signal<File[]>([]);
  readonly links = signal<string[]>([]);
  readonly sourcesValid = signal(false);
  readonly sourcesError = signal<SourcesError | null>(null);

  readonly creationResult = signal<CreationResult | null>(null);
  readonly creationValid = signal(false);
  readonly isSaving = signal(false);

  /** Validity of each step before the final one, in the order of the steps. */
  readonly stepValidity = computed(() => [
    this.datasetType() !== null,
    this.sourcesValid(),
    // the next step is opened automatically when the response has been received
    false,
  ]);

  readonly submitLabel = computed(() => {
    if (!this.navigation().isLast()) return "Weiter";
    return this.isSaving() ? "Wird erstellt ..." : "Erstellen";
  });

  readonly isSubmitDisabled = computed(() => {
    const navigation = this.navigation();
    if (navigation.isLast()) return this.isSaving() || !this.creationValid();
    return !this.stepValidity()[navigation.selectedIndex()];
  });

  constructor() {
    // the error does not apply anymore when the sources have been changed
    effect(() => {
      this.files();
      this.links();
      untracked(() => this.sourcesError.set(null));
    });

    // cancel the request when leaving the processing step, e.g. by going back
    effect(() => {
      if (this.navigation().selectedIndex() !== PROCESSING_STEP) {
        untracked(() => this.cancelCreation());
      }
    });

    inject(DestroyRef).onDestroy(() => this.cancelCreation());
  }

  next() {
    const navigation = this.navigation();

    if (navigation.isLast()) {
      this.createDataset();
      return;
    }

    const isSourcesStep = navigation.selectedIndex() === SOURCES_STEP;

    navigation.next();
    if (isSourcesStep) this.create();
  }

  back() {
    const navigation = this.navigation();

    // the processing step cannot be opened again, so go back to the sources
    if (navigation.selectedIndex() > PROCESSING_STEP) {
      navigation.select(SOURCES_STEP);
    } else {
      navigation.previous();
    }
  }

  // Create attributes with AI from the sources.
  private create() {
    this.cancelCreation();
    this.sourcesError.set(null);
    this.creationResult.set(null);

    // the backend expects normalized links, so that it loads the same address as a browser
    const links = this.links().map((link) => normalizeUrl(link) ?? link);

    this.creation = this.aiService
      .createDataset(this.files(), links)
      .subscribe({
        next: (result) => {
          this.creationResult.set(result);
          this.navigation().next();
        },
        error: (error) => {
          this.sourcesError.set(toSourcesError(error));
          this.navigation().previous();
        },
      });
  }

  // Create a real dataset in the catalog.
  private async createDataset() {
    const creation = this.finalStep()?.getCreation();
    if (!creation || this.isSaving()) return;

    const hasFiles = creation.files.length > 0;

    this.isSaving.set(true);
    let saved: DocumentWithMetadata;
    try {
      saved = await firstValueFrom(
        this.documentService.save(
          SaveOptions.createNewDocument(
            creation.data as any,
            this.datasetType(),
            creation.parent,
            false,
            creation.pathIds,
            // skipFormUpdate: skip updating form, if files are pending for upload.
            // the dataset will be saved again, when the files are attached, and the form will be updated.
            hasFiles,
          ),
        ),
      );
    } catch (error) {
      // the dialog stays open, so that the values are not lost
      this.isSaving.set(false);
      this.errorHandler.handleError(error);
      return;
    }

    // Upload files if available.
    let attachError: unknown = null;
    if (hasFiles) {
      try {
        await this.attachFiles(saved, creation);
      } catch (error) {
        attachError = error;
      }
    }

    // The dialog is closed even if the files could not be attached, since the dataset exists
    // already. The files can be uploaded again in the main form.
    this.dialogRef.close();
    await this.router.navigate([
      ConfigService.catalogId + "/form",
      { id: saved.metadata.uuid },
    ]);
    if (attachError) {
      const detail = (attachError as { message?: string })?.message;
      this.errorHandler.handleError(
        new IgeError(
          "Der Datensatz wurde erstellt, aber die Dateien konnten nicht angehängt werden." +
            (detail ? ` ${detail}` : ""),
        ),
      );
    }
  }

  // Files can only be uploaded for an existing dataset.
  // They are kept when the dataset is saved with references to them.
  private async attachFiles(saved: DocumentWithMetadata, creation: Creation) {
    for (const file of creation.files) {
      await this.uploadService.uploadFile(saved.metadata.uuid, file);
    }

    const lastModified = new Date();
    const fileReferences = creation.fileReferences.map((entry) =>
      Object.fromEntries(
        Object.entries(entry).map(([key, value]) => [
          key,
          value?.asLink === false ? { ...value, lastModified } : value,
        ]),
      ),
    );

    await firstValueFrom(
      this.documentService.save({
        id: saved.metadata.wrapperId,
        version: saved.metadata.version,
        type: this.datasetType(),
        data: { ...saved.document, [FILE_REFERENCES_KEY]: fileReferences },
        isNewDoc: false,
        isAddress: false,
        // the form is loaded by the navigation afterwards
        dontUpdateForm: true,
      }),
    );
  }

  // The backend may continue to process a cancelled request.
  private cancelCreation() {
    this.creation?.unsubscribe();
    this.creation = undefined;
  }
}
