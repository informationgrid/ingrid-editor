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
import { Injectable } from "@angular/core";
import { HttpClient, HttpErrorResponse } from "@angular/common/http";
import { ConfigService } from "../../services/config/config.service";
import { firstValueFrom, Observable } from "rxjs";
import { catchError } from "rxjs/operators";
import { IgeError } from "../../models/ige-error";

export type ExtractOption = "RENAME" | "REPLACE";

export class UploadError {
  status: number;
  message: string;
  data: any;

  constructor(status: number, message: string, data: any) {
    this.status = status;
    this.message = this.translate(status, message);
    this.data = data;
  }

  translate(status: number, message: string) {
    switch (status) {
      case 401:
        return "Sie haben keine Berechtigung, die Datei hochzuladen.";
    }
    if (message === "Chunk checksum mismatch") {
      return "Die Prüfsumme eines Chunks stimmt nicht überein. Bitte laden Sie die Datei erneut hoch.";
    }
    if (
      message ===
      "Combined checksum mismatch: chunk order or content is incorrect"
    ) {
      return "Die Reihenfolge der Chunk Prüfsummen ist inkorrekt. Bitte laden Sie die Datei erneut hoch.";
    }
    if (message === "The file already exists.") {
      return "Die Datei existiert bereits. Ein Speichern des Dokuments ist evtl. hilfreich, um verwaiste Dateien endgültig zu löschen. Alternative stehen folgende Optionen zur Verfügung:";
    } else if (message.includes("In order to update the catalog")) {
      return "Der Katalog existiert bereits. Wenn Sie ihn aktualisieren möchten, so müssen Sie die Option 'bestehenden Katalog aktualisieren' aktivieren.";
    } else {
      return message;
    }
  }
}

@Injectable({
  providedIn: "root",
})
export class UploadService {
  private readonly backendUrl: string;

  constructor(
    private http: HttpClient,
    configService: ConfigService,
  ) {
    this.backendUrl = configService.getConfiguration().backendUrl;
  }

  extractUploadedFilesOnServer(
    docId: string,
    fileId: string,
    option?: ExtractOption,
  ) {
    const requestOptions = option ? `?conflict=${option}` : "";
    return this.http.get(
      `${this.backendUrl}upload/extract/${docId}/${fileId}${requestOptions}`,
    );
  }

  /**
   * Uploads a file to the unsaved files of a dataset without the upload component.
   * The chunks and checksums are the same as those of UploadComponent.
   * An existing file with the same name is not replaced.
   * The file is only kept, when the dataset is saved with a reference to it afterward.
   */
  async uploadFile(docUuid: string, file: File): Promise<void> {
    // the same as the default of Flow.js
    const chunkSize = 1024 * 1024;
    const totalChunks = Math.max(1, Math.ceil(file.size / chunkSize));
    const identifier = crypto.randomUUID();
    const uploadAttempt = crypto.randomUUID();
    const checksums: string[] = [];

    for (let index = 0; index < totalChunks; index++) {
      const chunk = file.slice(index * chunkSize, (index + 1) * chunkSize);
      const checksum = await sha256(await chunk.arrayBuffer());
      checksums.push(checksum);

      const body = new FormData();
      body.append("file", chunk, file.name);
      body.append("replace", "false");
      body.append("flowChunkNumber", String(index + 1));
      body.append("flowTotalChunks", String(totalChunks));
      body.append("flowCurrentChunkSize", String(chunk.size));
      body.append("flowTotalSize", String(file.size));
      body.append("flowIdentifier", identifier);
      body.append("flowFilename", file.name);
      body.append("chunkChecksum", checksum);
      body.append("uploadAttempt", uploadAttempt);
      // only the last chunk sends the checksum of all chunks
      if (index === totalChunks - 1) {
        const combined = new TextEncoder().encode(checksums.join(""));
        body.append("combinedChecksum", await sha256(combined));
      }

      try {
        await firstValueFrom(
          this.http.post(`${this.backendUrl}upload/${docUuid}`, body),
        );
      } catch (error) {
        throw this.toUploadError(error);
      }
    }
  }

  private toUploadError(error: unknown): UploadError | unknown {
    if (!(error instanceof HttpErrorResponse)) return error;
    const detail = error.error ?? {};
    return new UploadError(
      error.status,
      detail.message ?? detail.errorText ?? error.message,
      detail.errorData,
    );
  }

  downloadFile(docUuid: string, uri: string, $event: MouseEvent) {
    $event.stopImmediatePropagation();
    $event.stopPropagation();
    $event.preventDefault();

    let start = uri.lastIndexOf("/") + 1;
    const filename = uri.substring(start);
    uri = this.preEncodeUri(uri);
    this.getFile(docUuid, uri)
      .pipe(catchError((error) => this.handleDownloadError(error)))
      .subscribe((data) => this.handleDownloadProcess(data, filename));
  }

  /**
   * Manually encodes '+' and '%' as they are not otherwise.
   * Necessary because of angular bug.
   * See Ticket https://github.com/angular/angular/issues/11058
   * @param uri
   */
  preEncodeUri(uri: string): string {
    return uri.replace("%", "%25").replace("+", "%2B");
  }

  private handleDownloadProcess(hash: String, filename: string) {
    const downloadLink = document.createElement("a");
    downloadLink.href = `${this.backendUrl}upload/download/${hash}`;
    downloadLink.setAttribute("download", filename);
    document.body.appendChild(downloadLink);
    downloadLink.click();
    downloadLink.remove();
  }

  getFile(docUuid: string, uri: string): Observable<String> {
    return this.http.get(`${this.backendUrl}upload/${docUuid}/${uri}`, {
      responseType: "text",
    });
  }

  private handleDownloadError(error: HttpErrorResponse): Observable<String> {
    const message =
      error.status === 404
        ? "Die Datei konnte nicht gefunden werden"
        : error.message;
    throw new IgeError(message);
  }
}

export async function sha256(bytes: BufferSource): Promise<string> {
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(digest), (byte) =>
    byte.toString(16).padStart(2, "0"),
  ).join("");
}
