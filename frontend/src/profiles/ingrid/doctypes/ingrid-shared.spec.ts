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
import { FormControl, FormGroup } from "@angular/forms";
import { describe, expect, it, vi } from "vitest";
import { IngridShared } from "./ingrid-shared";
import { FREE_THESAURUS, KeywordAnalysisResult } from "../utils/keywords";

describe("IngridShared keyword entry", () => {
  function createDoctype(analysis: KeywordAnalysisResult | Error) {
    const keywordAnalysis = {
      analyzeKeywords:
        analysis instanceof Error
          ? vi.fn().mockRejectedValue(analysis)
          : vi.fn().mockResolvedValue(analysis),
      updateForm: vi.fn(),
    };
    const doctype = Object.assign(Object.create(IngridShared.prototype), {
      keywordAnalysis,
      snack: {
        dismiss: vi.fn(),
        openFromComponent: vi.fn(),
      },
      thesaurusTopics: false,
    });
    return { doctype, keywordAnalysis };
  }

  it("applies partial assignments while retaining failure details for the report", async () => {
    const unavailable = { id: "gemet", label: "GEMET" };
    const assignment = {
      thesaurus: FREE_THESAURUS,
      value: { label: "Wald" },
      label: "Wald",
      found: true,
    };
    const { doctype, keywordAnalysis } = createDoctype({
      outcomes: [
        { input: "Wald", result: assignment, failedThesauri: [unavailable] },
      ],
      failedThesauri: [unavailable],
    });
    const form = new FormGroup({});
    const field = {
      form,
      formControl: new FormControl("Wald"),
    };

    await doctype["analyzeKeywords"](field);

    expect(keywordAnalysis.updateForm).toHaveBeenCalledWith(
      [assignment],
      form,
      false,
    );
    expect(doctype.snack.openFromComponent).toHaveBeenCalledWith(
      expect.any(Function),
      expect.objectContaining({
        data: expect.objectContaining({ failedThesauri: [unavailable] }),
        announcementMessage: expect.stringContaining("GEMET"),
        politeness: "assertive",
      }),
    );
    expect(field.formControl.value).toBe("");
  });

  it("restores the original entry if an unexpected analysis error occurs", async () => {
    const { doctype } = createDoctype(new Error("Unexpected failure"));
    const field = {
      form: new FormGroup({}),
      formControl: new FormControl("Keep this keyword"),
    };

    await expect(doctype["analyzeKeywords"](field)).rejects.toThrow();

    expect(field.formControl.value).toBe("Keep this keyword");
    expect(field.formControl.enabled).toBe(true);
  });

  it("uses the snackbar default announcement for a complete analysis", async () => {
    const { doctype } = createDoctype({
      outcomes: [],
      failedThesauri: [],
    });
    const field = {
      form: new FormGroup({}),
      formControl: new FormControl("Wald"),
    };

    await doctype["analyzeKeywords"](field);

    expect(doctype.snack.openFromComponent).toHaveBeenCalledWith(
      expect.any(Function),
      expect.not.objectContaining({
        announcementMessage: expect.anything(),
        politeness: "assertive",
      }),
    );
  });
});
