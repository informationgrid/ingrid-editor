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
import { ThesaurusResult } from "../components/thesaurus-result";
import { HttpClient, HttpErrorResponse } from "@angular/common/http";
import { firstValueFrom, timeout, TimeoutError } from "rxjs";
import { ConfigService } from "../../../app/services/config/config.service";
import { inject, Injectable } from "@angular/core";
import { MatSnackBar } from "@angular/material/snack-bar";
import { FormArray, FormGroup } from "@angular/forms";
import { CodelistStore } from "../../../app/store/codelist/codelist.store";

export interface KeywordSectionOptions {
  priorityDataset?: boolean;
  spatialScope?: boolean;
  thesaurusTopics?: boolean;
  inspireTopics?: boolean;
  mobilithekTopics?: boolean;
}

export interface Thesaurus {
  id: string;
  label: string;
  type: "external" | "codelist" | "free";
  modelPath: string;
  codelistId?: string;
  isEnabled?: (form: FormGroup | FormArray) => boolean;
  actionAfterAdd?: () => void;
}

export interface UnavailableThesaurus {
  id: string;
  label: string;
}

export interface KeywordAnalysisOutcome {
  input: string;
  /**
   * Always set: the keyword thesauri end with the always-enabled
   * {@link FREE_THESAURUS}, which accepts every keyword.
   */
  result: ThesaurusResult;
  /** Thesauri that could not be checked for this input (HTTP error, timeout). */
  failedThesauri: UnavailableThesaurus[];
}

export interface KeywordAnalysisResult {
  outcomes: KeywordAnalysisOutcome[];
  failedThesauri: UnavailableThesaurus[];
}

/**
 * - "assigned": affected keywords were assigned to the next available
 *   thesaurus, usually the free keywords (keyword input, GetCapabilities).
 * - "unchanged": affected keywords were left as they are (consolidation).
 */
export type UnavailableThesaurusOutcome = "assigned" | "unchanged";

export function getUnavailableThesaurusWarning(
  failedThesauri: UnavailableThesaurus[],
  outcome: UnavailableThesaurusOutcome = "assigned",
): string {
  const thesaurusNames = failedThesauri.map((thesaurus) => thesaurus.label);
  const consequence =
    outcome === "assigned"
      ? "Betroffene Schlagworte wurden einem nachrangigen Thesaurus oder den freien Schlagworten zugeordnet. Prüfen Sie die Zuordnung, sobald die Dienste wieder verfügbar sind."
      : "Betroffene Schlagworte bleiben unverändert. Wiederholen Sie die Konsolidierung, sobald die Dienste wieder verfügbar sind.";
  return `Die Schlagwortanalyse ist unvollständig. Folgende Thesauri konnten nicht geprüft werden: ${thesaurusNames.join(", ")}. ${consequence}`;
}

/** Maximum wait for a single external thesaurus request. */
export const EXTERNAL_THESAURUS_REQUEST_TIMEOUT_MS = 10_000;
/**
 * Maximum wait for all external lookups of one analysis. Lookups that would
 * start after the deadline are skipped and reported as unavailable, so a
 * hanging service cannot add a full request timeout per thesaurus.
 */
export const EXTERNAL_THESAURUS_LOOKUP_DEADLINE_MS = 30_000;

export const FREE_THESAURUS: Thesaurus = {
  id: "free",
  label: "Freie Schlagworte",
  modelPath: "keywords.free",
  type: "free",
};

@Injectable({ providedIn: "root" })
export class KeywordAnalysis {
  http = inject(HttpClient);
  private codelistStore = inject(CodelistStore);
  snack = inject(MatSnackBar);

  static inspireToIsoMapping = {
    "101": "13",
    "103": "13",
    "104": "3",
    "105": "13",
    "106": "15",
    "107": "18",
    "108": "12",
    "109": "7",
    "201": "6",
    "202": "10",
    "203": "10",
    "204": "8",
    "301": "3",
    "302": "17",
    "303": "8",
    "304": "15",
    "305": "9",
    "306": "19",
    "307": "17",
    "308": "17",
    "309": "1",
    "310": "16",
    "311": "15",
    "312": "8",
    "313": "4",
    "315": "14",
    "316": "14",
    "317": "2",
    "318": "2",
    "319": "2",
    "320": "5",
    "321": "5",
  };

  async analyzeKeywords(
    values: string[],
    thesauri: Thesaurus[],
    form: FormGroup | FormArray,
  ): Promise<KeywordAnalysisResult> {
    const enabledThesauri = thesauri.filter((t) => t.isEnabled?.(form) ?? true);
    const deadline = Date.now() + EXTERNAL_THESAURUS_LOOKUP_DEADLINE_MS;
    const outcomes = await Promise.all(
      values
        .map((item: string) => item.trim())
        .filter((item: string) => item.length > 0)
        .map((item) => this.assignKeyword(item, enabledThesauri, deadline)),
    );
    const failedThesauri = new Map<string, UnavailableThesaurus>();
    outcomes.forEach((outcome) =>
      outcome.failedThesauri.forEach((thesaurus) =>
        failedThesauri.set(thesaurus.id, thesaurus),
      ),
    );

    return { outcomes, failedThesauri: Array.from(failedThesauri.values()) };
  }

  updateForm(
    data: ThesaurusResult[],
    form: FormGroup | FormArray,
    thesaurusTopics: boolean,
  ) {
    let dirtyForm = false;

    data.forEach((item: ThesaurusResult) => {
      const keywordExists = this.keywordExists(item, form);
      const shouldUpdateIsoCategory =
        item.thesaurus?.id === "inspireTopics" && thesaurusTopics;

      if (item.status === "removed") {
        if (!keywordExists) return;

        this.removeKeyword(item, form);

        if (shouldUpdateIsoCategory) {
          this.updateIsoCategory(item.value, form, true);
        }

        dirtyForm = true;
        return;
      }

      if (keywordExists) return;

      this.addKeyword(item, form);

      if (shouldUpdateIsoCategory) {
        this.updateIsoCategory(item.value, form);
      }

      dirtyForm = true;
    });

    if (dirtyForm) {
      form.markAsDirty();
    }
  }

  updateIsoCategory(
    item: any,
    form: FormGroup | FormArray,
    doRemove: boolean = false,
  ) {
    const isoKey = KeywordAnalysis.inspireToIsoMapping[item.key];
    if (!isoKey) return;

    // check if exists and add if not
    const topicsCtrl = form.get("topicCategories");
    const alreadyExists = topicsCtrl.value.some(
      (topic: any) => topic.key === isoKey,
    );
    const isoValue = this.codelistStore.getCodelistEntryValueByKey(
      "527",
      isoKey,
    );

    if (!doRemove && !alreadyExists) {
      topicsCtrl.setValue([...topicsCtrl.value, { key: isoKey }]);
      this.snack.open(
        `Die abhängige ISO-Kategorie '${isoValue}' wurde ebenfalls hinzugefügt.`,
      );
    } else if (doRemove && alreadyExists) {
      topicsCtrl.setValue(
        topicsCtrl.value.filter((topic: any) => topic.key !== isoKey),
      );
      this.snack.open(
        `Die abhängige ISO-Kategorie '${isoValue}' wurde ebenfalls entfernt.`,
      );
    }
  }

  keywordExists(item: ThesaurusResult, form: FormGroup | FormArray): boolean {
    const thesaurusCtrl = form.get(item.thesaurus.modelPath.split("."));
    return thesaurusCtrl.value?.some((keyword: any) => {
      if (item.thesaurus.type == "codelist") {
        return keyword.key === item.value.key;
      } else {
        return keyword.label === item.value.label;
      }
    });
  }

  addKeyword(item: ThesaurusResult, form: FormGroup | FormArray) {
    const thesaurusCtrl = form.get(item.thesaurus.modelPath.split("."));
    thesaurusCtrl.setValue([...thesaurusCtrl.value, item.value]);
  }

  removeKeyword(item: ThesaurusResult, form: FormGroup | FormArray) {
    const thesaurusCtrl = form.get(item.thesaurus.modelPath.split("."));
    thesaurusCtrl.setValue(
      thesaurusCtrl.value.filter((keyword: any) => {
        if (item.thesaurus.type == "codelist") {
          return keyword.key !== item.value.key;
        } else {
          return keyword.label !== item.value.label;
        }
      }),
    );
  }

  private async assignKeyword(
    item: string,
    thesauri: Thesaurus[],
    deadline: number,
  ): Promise<KeywordAnalysisOutcome> {
    const failedThesauri: UnavailableThesaurus[] = [];
    for (const thesaurus of thesauri) {
      let result: ThesaurusResult;
      // TODO change to exhaustive switch case
      if (thesaurus.type === "codelist") {
        result = this.checkInCodelistThesaurus(item, thesaurus);
      } else if (thesaurus.type === "external") {
        const remaining = deadline - Date.now();
        if (remaining <= 0) {
          failedThesauri.push({ id: thesaurus.id, label: thesaurus.label });
          continue;
        }
        try {
          result = await this.checkInExternalThesaurus(
            item,
            thesaurus,
            Math.min(remaining, EXTERNAL_THESAURUS_REQUEST_TIMEOUT_MS),
          );
        } catch (error) {
          if (!this.isExternalLookupFailure(error)) throw error;
          failedThesauri.push({ id: thesaurus.id, label: thesaurus.label });
          continue;
        }
      } else {
        // Thesaurus Type free
        result = this.addFreeKeyword(item, thesaurus);
      }
      if (result.found) {
        return { input: item, result, failedThesauri };
      }
      console.log(result, "not found");
    }

    throw new Error(
      `Keyword '${item}' was not assigned: the keyword thesauri must end with the free keyword thesaurus`,
    );
  }

  private isExternalLookupFailure(error: unknown): boolean {
    return error instanceof HttpErrorResponse || error instanceof TimeoutError;
  }

  checkInCodelistThesaurus(
    item: string,
    thesaurus: Thesaurus,
  ): ThesaurusResult {
    const codeListEntry = this.codelistStore.getCodelistEntryByValue(
      thesaurus.codelistId,
      item,
      "de",
      false,
    );
    const id = codeListEntry?.id;
    const label = codeListEntry?.fields["de"];
    return {
      thesaurus: thesaurus,
      found: id !== undefined,
      value:
        id !== undefined
          ? { key: id, value: label, _codelistId: thesaurus.codelistId }
          : null,
      label: label,
    };
  }

  private addFreeKeyword(item: string, thesaurus: Thesaurus): ThesaurusResult {
    return {
      found: true,
      value: { label: item },
      label: item,
      thesaurus: thesaurus,
    };
  }

  private async checkInExternalThesaurus(
    item: string,
    thesaurus: Thesaurus,
    timeoutMs: number,
  ): Promise<ThesaurusResult> {
    const url = `${ConfigService.backendApiUrl}keywords/${thesaurus.id}?q=${encodeURI(item)}&type=EXACT`;
    const response = await firstValueFrom(
      this.http.get<any[]>(url).pipe(timeout({ first: timeoutMs })),
    );
    if (response.length > 0) {
      return {
        thesaurus: thesaurus,
        found: true,
        value: response[0],
        label: response[0].label,
      };
    }
    return { thesaurus: thesaurus, found: false, value: null, label: item };
  }
}
