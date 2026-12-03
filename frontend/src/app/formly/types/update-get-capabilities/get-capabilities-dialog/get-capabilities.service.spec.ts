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
import { FormGroup } from "@angular/forms";
import { afterEach, describe, expect, it, vi } from "vitest";
import { GetCapabilitiesService } from "./get-capabilities.service";
import {
  FREE_THESAURUS,
  getUnavailableThesaurusWarning,
  KeywordAnalysisResult,
  Thesaurus,
} from "../../../../../profiles/ingrid/utils/keywords";

describe("GetCapabilitiesService keyword import", () => {
  const gemet: Thesaurus = {
    id: "gemet",
    label: "GEMET",
    modelPath: "keywords.gemet",
    type: "external",
  };
  const umthes: Thesaurus = {
    id: "umthes",
    label: "UMTHES",
    modelPath: "keywords.umthes",
    type: "external",
  };

  afterEach(() => vi.restoreAllMocks());

  it("keeps reachable assignments and fallbacks and returns unavailable source details", async () => {
    const analysis: KeywordAnalysisResult = {
      outcomes: [
        {
          input: "Reachable",
          result: {
            thesaurus: umthes,
            value: { id: "1", label: "Reachable" },
            label: "Reachable",
            found: true,
          },
          failedThesauri: [{ id: gemet.id, label: gemet.label }],
        },
        {
          input: "Fallback",
          result: {
            thesaurus: FREE_THESAURUS,
            value: { label: "Fallback" },
            label: "Fallback",
            found: true,
          },
          failedThesauri: [{ id: gemet.id, label: gemet.label }],
        },
      ],
      failedThesauri: [{ id: gemet.id, label: gemet.label }],
    };
    const analyzeKeywords = vi.fn().mockResolvedValue(analysis);
    const service = Object.assign(
      Object.create(GetCapabilitiesService.prototype),
      {
        geoserviceThesauri: [gemet, umthes, FREE_THESAURUS],
        keywordAnalysis: { analyzeKeywords },
      },
    ) as GetCapabilitiesService;
    const model = {
      keywords: { gemet: [], umthes: [], free: [] },
      temporal: { event: {} },
    };

    const unavailableThesauri = await service.applyChangesToModel(
      model,
      { keywords: ["Reachable", "Fallback"] } as any,
      1,
      new FormGroup({}),
    );

    expect(model.keywords.umthes).toEqual([{ id: "1", label: "Reachable" }]);
    expect(model.keywords.free).toEqual([{ label: "Fallback" }]);
    expect(unavailableThesauri).toEqual([{ id: "gemet", label: "GEMET" }]);
    expect(getUnavailableThesaurusWarning(unavailableThesauri)).toContain(
      "GEMET",
    );
  });

  it("falls back to free keywords on unexpected analysis errors and reports all thesauri as unchecked", async () => {
    vi.spyOn(console, "error").mockImplementation(() => {});
    const analyzeKeywords = vi
      .fn()
      .mockRejectedValue(new Error("Unexpected failure"));
    const service = Object.assign(
      Object.create(GetCapabilitiesService.prototype),
      {
        geoserviceThesauri: [gemet, umthes, FREE_THESAURUS],
        keywordAnalysis: { analyzeKeywords },
      },
    ) as GetCapabilitiesService;
    const model = {
      title: undefined as string,
      keywords: { gemet: [], free: [] },
      temporal: { event: {} },
    };

    const unavailableThesauri = await service.applyChangesToModel(
      model,
      { keywords: [" Keep me ", " "], title: "Imported" } as any,
      1,
      new FormGroup({}),
    );

    expect(model.keywords.free).toEqual([{ label: "Keep me" }]);
    expect(model.keywords.gemet).toEqual([]);
    expect(model.title).toBe("Imported");
    expect(unavailableThesauri).toEqual([
      { id: "gemet", label: "GEMET" },
      { id: "umthes", label: "UMTHES" },
    ]);
  });
});
