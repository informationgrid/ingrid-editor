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
import { HttpErrorResponse } from "@angular/common/http";

/**
 * An error of the request to create a dataset, which is shown with the sources.
 * The texts are keys of the translation within `ai.create`.
 */
export interface SourcesError {
  message: string;
  /** The affected files or links, grouped by their problem. */
  groups: { title: string; items: string[] }[];
  /** Helps to find the error in the log of the server. */
  errorId?: string;
}

/**
 * Converts an error of the backend into a message for users.
 *
 * Only expected errors are described in detail. The text of other errors is not shown, since it is
 * technical and could contain internal details, e.g. of the MCP server.
 */
export function toSourcesError(error: unknown): SourcesError {
  if (!(error instanceof HttpErrorResponse)) return withMessage("general");

  const body = error.error;
  switch (body?.errorCode) {
    case "AI_SOURCES_MISSING":
      return withMessage("sourcesMissing");
    case "AI_FILES_EMPTY":
      return withMessage("filesEmpty");
    case "AI_SOURCES_TOO_LARGE":
      return withMessage("sourcesTooLarge");
    case "AI_SOURCES_UNSUPPORTED":
      return {
        message: "sourcesUnsupported",
        groups: [group("unsupportedSources", body.data?.sources)],
      };
    case "AI_LINKS_INVALID":
      return {
        message: "linksInvalid",
        groups: [
          group("linksNotLoaded", body.data?.notLoaded),
          group("linksToWebsites", body.data?.websites),
        ].filter((item) => item.items.length > 0),
      };
  }

  switch (error.status) {
    case 0:
      return withMessage("serverUnreachable");
    case 403:
      return withMessage("noPermission");
    case 404:
      return withMessage("notConfigured");
    // the size of the whole request exceeds the limit of the server
    case 413:
      return withMessage("sourcesTooLarge");
  }

  return { ...withMessage("general"), errorId: body?.errorId ?? undefined };
}

function withMessage(message: string): SourcesError {
  return { message, groups: [] };
}

function group(title: string, items: unknown): SourcesError["groups"][number] {
  return { title, items: Array.isArray(items) ? items.map(String) : [] };
}
