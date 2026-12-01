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
  AfterViewInit,
  Component,
  computed,
  DestroyRef,
  inject,
  input,
  output,
  Signal,
  viewChild,
  ChangeDetectionStrategy,
} from "@angular/core";
import {
  animate,
  state,
  style,
  transition,
  trigger,
} from "@angular/animations";
import { FlowConfig, NgxFlowModule, Transfer } from "@flowjs/ngx-flow";
import { map, skip } from "rxjs/operators";
import { IgeError } from "../../models/ige-error";
import { BehaviorSubject, combineLatest, Subject } from "rxjs";
import { TransfersWithErrorInfo } from "./TransferWithErrors";
import { UploadError, UploadService } from "./upload.service";
import { TranslocoService } from "@jsverse/transloco";
import { MatIcon } from "@angular/material/icon";
import { MatButton } from "@angular/material/button";
import { UploadItemComponent } from "./upload-item/upload-item.component";
import { AsyncPipe } from "@angular/common";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { FlowChunk } from "flowjs";

@Component({
  selector: "ige-file-upload",
  templateUrl: "./upload.component.html",
  styleUrls: ["./upload.component.scss"],
  animations: [
    trigger("fadeInOut", [
      state("in", style({ opacity: 100 })),
      transition("* => void", [animate(300, style({ opacity: 0 }))]),
    ]),
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [NgxFlowModule, MatIcon, MatButton, UploadItemComponent, AsyncPipe],
})
export class UploadComponent implements AfterViewInit {
  private destroyRef = inject(DestroyRef);

  /** Link text */
  readonly text = input(
    this.transloco.translate("form.placeholder.chooseFile"),
  );
  /** Name used in form which will be sent in HTTP request. */
  readonly param = input("file");
  /** Target URL for file uploading. */
  readonly targetAnalyze = input(undefined);

  /** File extension that accepted, same as 'accept' of <input type="file" />.
   By the default, it's set to 'image/*'. */
  readonly accept = input("*.*");

  /* automatically upload files after drop/select, otherwise they are only listed */
  readonly autoupload = input(true);

  /* hide everything except the progressed files */
  readonly showOnlyProgress = input(false);

  /* allow only specific file types when given */
  readonly allowedUploadTypes = input<string[]>(undefined);

  infoText = input<string>();
  enableFileUploadOverride = input<boolean>();
  enableFileUploadReuse = input<boolean>();
  enableFileUploadRename = input<boolean>();
  requireMergeConfirmation = input(false);

  readonly complete = output<void>();
  readonly chosenFiles = output<TransfersWithErrorInfo[]>();
  readonly removeFile = output<string>();

  readonly flow = viewChild<FlowConfig>("flow");

  target = input.required<string>();
  multiple = input<boolean>();
  dropZoneText = computed(() =>
    this.multiple()
      ? "Datei(en) zum Hochladen hier ablegen"
      : "Datei zum Hochladen hier ablegen",
  );
  flowConfig: Signal<flowjs.FlowOptions> = computed(() => ({
    target: this.target(),
    testChunks: false,
    forceChunkSize: false,
    maxChunkRetries: 2,
    permanentErrors: [400, 404, 413, 415, 500, 501],
    // Flow.js calls this for each chunk before sending it. The callback resumes
    // the upload explicitly through preprocessFinished()
    preprocess: (chunk: FlowChunk) => void this.prepareChecksums(chunk),
  }));

  // Use the chunks as identifier because they are rebuilt on flowFile.retry().
  // The FlowFile itself can cause stale chunks
  private checksumCache = new WeakMap<
    readonly FlowChunk[],
    { checksums: Map<number, string>; uploadAttempt: string }
  >();
  private existingFiles = new WeakSet<flowjs.FlowFile>();

  private getChecksumCache(chunks: readonly FlowChunk[]) {
    let cache = this.checksumCache.get(chunks);

    if (!cache) {
      cache = {
        checksums: new Map<number, string>(),
        uploadAttempt: crypto.randomUUID(),
      };
      this.checksumCache.set(chunks, cache);
    }

    return cache;
  }

  /**
   * Extend chunk.getParams function by adding the chunkChecksum, the uploadAttempt and the
   * combinedChecksum if present.
   * @param chunk
   * @param chunkChecksum
   * @param uploadAttempt
   * @param combinedChecksum
   * @private
   */
  private addChecksumParams(
    chunk: FlowChunk,
    chunkChecksum: string,
    uploadAttempt: string,
    combinedChecksum?: string,
  ) {
    const getParams = chunk.getParams.bind(chunk);
    chunk.getParams = () => ({
      ...getParams(),
      chunkChecksum,
      uploadAttempt,
      ...(combinedChecksum !== undefined && { combinedChecksum }), // add combinedChecksum only if present
    });
  }

  // preprocessFinished() is available at runtime, but missing from Flow.js typings.
  private finishPreprocessing(chunk: FlowChunk) {
    (chunk as FlowChunk & { preprocessFinished(): void }).preprocessFinished();
  }

  /**
   * Prepare checksum parameters for a chunk upload.
   * The combined checksum is only sent by the last chunk.
   */
  private async prepareChecksums(chunk: FlowChunk) {
    const file = chunk.fileObj;
    const chunks = file.chunks;

    const checksum = await calculateChecksum(chunk);

    if (file.chunks !== chunks || !chunks.includes(chunk)) {
      console.warn(`Stale chunks detected. Retry uploading ${file.name}`);
      return;
    }

    const cache = this.getChecksumCache(chunks);
    cache.checksums.set(chunk.offset, checksum);

    if (cache.checksums.size > chunks.length) {
      throw new Error("More checksums than chunks");
    }

    let combinedChecksum: string;

    if (cache.checksums.size === chunks.length) {
      const orderedChecksums = chunks.map((fileChunk) => {
        const checksum = cache.checksums.get(fileChunk.offset);

        if (checksum === undefined) {
          throw new Error(`Missing checksum for chunk ${fileChunk.offset}`);
        }

        return checksum;
      });

      combinedChecksum = await sha256(
        new TextEncoder().encode(orderedChecksums.join("")),
      );
    }

    this.addChecksumParams(
      chunk,
      checksum,
      cache.uploadAttempt,
      combinedChecksum,
    );
    this.finishPreprocessing(chunk);
  }

  _errors: { [x: string]: UploadError } = {};
  errors = new BehaviorSubject<{ [x: string]: UploadError }>({});
  filesForUpload = new Subject<TransfersWithErrorInfo[]>();

  /* characters that are forbidden within file name */
  private forbiddenCharInName = "<>:'\"%$/|?*";

  // parameters to send with the upload information
  additionalParameters = input<any>({});

  constructor(
    private uploadService: UploadService,
    private transloco: TranslocoService,
  ) {}

  ngAfterViewInit() {
    combineLatest([this.errors, this.flow().transfers$])
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        skip(1), // do not use initial value
        map((result) =>
          (result as any)[1].transfers.map((transfer: Transfer) => {
            let error = result[0][transfer.id];
            const useExisting = this.existingFiles.has(transfer.flowFile);
            if (this.requireMergeConfirmation() && !useExisting) {
              if (
                transfer.success &&
                !this.getMergeResponse(transfer.flowFile)
              ) {
                error = error ?? this.unconfirmedUploadError();
                transfer = { ...transfer, success: false };
              } else if (error) {
                transfer = { ...transfer, success: false };
              }
            } else if (useExisting) {
              transfer = { ...transfer, success: true };
            }
            return new TransfersWithErrorInfo(error, transfer);
          }),
        ),
      )
      .subscribe((result) => {
        this.filesForUpload.next(result);
        this.chosenFiles.emit(result);
      });

    this.flow()
      .events$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(async (event) => {
        try {
          if (this.autoupload() && event.type === "filesSubmitted") {
            const flowFiles = <flowjs.FlowFile[]>event.event[0];
            this.resetParametersForSubmittedFiles(flowFiles);
            this.flow().upload();
          } else if (event.type === "fileError") {
            this.handleUploadError(event.event);
          } else if (event.type === "fileSuccess") {
            const flowFile = <flowjs.FlowFile>event.event[0];
            const fileIdentifier = this.getFileIdentifier(event.event);
            const mergeResponse = this.requireMergeConfirmation()
              ? this.getMergeResponse(flowFile)
              : null;
            if (this.requireMergeConfirmation() && !mergeResponse) {
              this._errors[fileIdentifier] = this.unconfirmedUploadError();
              this.errors.next(this._errors);
              return;
            }
            const messageSuccess =
              mergeResponse ?? this.getMessageFromResponse(event.event[2].xhr);
            this._errors[fileIdentifier] = null;
            this.errors.next(this._errors);
            this.complete.emit(messageSuccess);
          }
        } catch (e: any) {
          console.error("Error uploading file", e);
          throw new IgeError(e);
        }
      });

    this.flow().flowJs.on("filesAdded", (files) => {
      const invalidFile = this.validateFileNames(files);
      if (invalidFile != undefined) {
        throw new IgeError(
          `Der Dateiname von [${invalidFile.name}] enthält ein ungültiges Zeichen [${invalidFile.char}].
          Bitte korrigieren Sie den Dateinamen und laden Sie die Datei erneut hoch.`,
        );
      }
      const invalidFormat = this.validateUploadTypes(files);
      if (invalidFormat != undefined) {
        const allowedTypes = this.allowedUploadTypes().join(", ");
        throw new IgeError(
          `Das Hochladen von Dateien im [${invalidFormat}] Format ist nicht erlaubt.
           Zugelassene Dateiformate sind: ${allowedTypes}.`,
        );
      }
      return true;
    });
  }

  // it returns the name of file and its invalid character when found
  private validateFileNames(files: flowjs.FlowFile[]): { name; char } {
    const forbiddenChars = this.forbiddenCharInName.split("");
    for (const file of files) {
      for (const char of forbiddenChars) {
        if (file.name.includes(char)) return { name: file.name, char: char };
      }
    }
  }

  // it returns an invalid upload type when identified
  private validateUploadTypes(files: flowjs.FlowFile[]): string {
    const allowedUploadTypes = this.allowedUploadTypes();
    if (allowedUploadTypes == undefined) return;
    for (const file of files) {
      const type = file.getType();
      const isTypeAllowed = allowedUploadTypes.includes(type);
      if (!isTypeAllowed) return type;
    }
  }

  /**
   * Configures the upload query parameters for the submitted files.
   *
   * Rebuilds the Flow.js query parameters from the current
   * {@link additionalParameters} and applies them to the upload requests.
   * Any previously configured query parameters are "reset".
   *
   * @param flowFiles The submitted Flow.js files.
   */
  private resetParametersForSubmittedFiles(flowFiles: flowjs.FlowFile[]) {
    const options = this.additionalParameters();
    const params: any = {};
    if (options) params.options = JSON.stringify(options);
    flowFiles.forEach((file) => (file.flowObj.opts.query = { ...params }));
  }

  isDragged = false;
  counter = 0;

  setDragged(isDragged: boolean) {
    if (isDragged) {
      this.counter++;
      this.isDragged = true;
    } else {
      this.counter--;
      if (this.counter === 0) {
        this.isDragged = false;
      }
    }
  }

  getIdentifier(index, item: TransfersWithErrorInfo) {
    return item.transfer.id;
  }

  updateFileToUseExisting(transfer: Transfer) {
    this._errors[transfer.id] = null;
    this.existingFiles.add(transfer.flowFile);
    transfer.success = true;
    this.errors.next(this._errors);
    this.complete.emit();
  }

  private handleUploadError(event: flowjs.FlowEventFromEventName<any>) {
    const errorResponse = event[2].xhr;

    const fileIdentifier = this.getFileIdentifier(event);

    const detail = this.getMessageFromResponse(errorResponse);

    let message = detail.message ?? detail.errorText,
      data = detail.errorData ?? detail.errorId;

    if (detail.errorText === "IllegalSizeException") {
      if (detail.errorData.limitType === "FILE") {
        message = this.transloco
          .translate("upload.errorMessages.fileSize")
          .replace("{maxSize}", detail.errorData.maxSize);
      } else if (detail.errorData.limitType === "DIRECTORY") {
        message = this.transloco
          .translate("upload.errorMessages.directorySize")
          .replace("{maxSize}", detail.errorData.maxSize);
      }
    }

    this._errors[fileIdentifier] = new UploadError(
      errorResponse.status,
      message,
      data,
    );
    this.errors.next(this._errors);
  }

  private getFileIdentifier(event: flowjs.FlowEventFromEventName<any>) {
    return (<flowjs.FlowFile>event[0]).uniqueIdentifier;
  }

  private getMessageFromResponse(error: XMLHttpRequest): any {
    try {
      return JSON.parse(error.responseText);
    } catch (ex) {
      return { message: error.responseText };
    }
  }

  private getMergeResponse(file: flowjs.FlowFile): any | null {
    for (const chunk of file.chunks) {
      const xhr = chunk.xhr;
      if (
        !xhr ||
        xhr.readyState !== 4 ||
        xhr.status < 200 ||
        xhr.status >= 300
      ) {
        continue;
      }
      try {
        const response = JSON.parse(xhr.responseText);
        if (
          response?.success === true &&
          Array.isArray(response.files) &&
          response.files.length > 0 &&
          response.files.every(
            (file: any) =>
              typeof file?.file === "string" && file.file.length > 0,
          )
        ) {
          return response;
        }
      } catch {
        // A missing or malformed response cannot confirm assembly.
      }
    }
    return null;
  }

  private unconfirmedUploadError(): UploadError {
    return new UploadError(
      0,
      this.transloco.translate("upload.errorMessages.unconfirmed"),
      null,
    );
  }

  async retryUpload(file: TransfersWithErrorInfo, parameter: any = {}) {
    this._errors[file.transfer.id] = null;
    const flowFile = file.transfer.flowFile;
    this.existingFiles.delete(flowFile);
    if (parameter.rename) {
      flowFile.name = parameter.altName;
    } else {
      const options = this.additionalParameters();
      const params: any = {};
      if (options) params.options = JSON.stringify(options);
      flowFile.flowObj.opts.query = {
        ...params,
        ...parameter,
      };
    }
    flowFile.retry();
  }
}

export async function calculateChecksum(chunk: FlowChunk): Promise<string> {
  const uploadFile = chunk.fileObj.file;
  const chunkBytes = await uploadFile
    .slice(chunk.startByte, chunk.endByte)
    .arrayBuffer();
  return await sha256(chunkBytes);
}

export async function sha256(bytes: BufferSource): Promise<string> {
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(digest), (byte) =>
    byte.toString(16).padStart(2, "0"),
  ).join("");
}
