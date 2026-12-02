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
import { HttpClient, HttpErrorResponse } from "@angular/common/http";
import { FormGroup } from "@angular/forms";
import { TestBed } from "@angular/core/testing";
import { MatSnackBar } from "@angular/material/snack-bar";
import { CodelistStore } from "../../../app/store/codelist/codelist.store";
import {
  EXTERNAL_THESAURUS_LOOKUP_DEADLINE_MS,
  EXTERNAL_THESAURUS_REQUEST_TIMEOUT_MS,
  FREE_THESAURUS,
  KeywordAnalysis,
  Thesaurus,
} from "./keywords";
import { NEVER, of, throwError } from "rxjs";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

describe("KeywordAnalysis", () => {
  let service: KeywordAnalysis;
  let httpGet: ReturnType<typeof vi.fn>;
  let codelistLookup: ReturnType<typeof vi.fn>;

  const gemet = externalThesaurus("gemet", "GEMET");
  const umthes = externalThesaurus("umthes", "Umthes-Schlagworte");
  const codelist: Thesaurus = {
    id: "local",
    label: "Lokale Liste",
    type: "codelist",
    modelPath: "keywords.local",
    codelistId: "123",
  };
  const form = new FormGroup({});

  beforeEach(() => {
    httpGet = vi.fn(() => of([]));
    codelistLookup = vi.fn(() => undefined);
    TestBed.configureTestingModule({
      providers: [
        KeywordAnalysis,
        { provide: HttpClient, useValue: { get: httpGet } },
        {
          provide: CodelistStore,
          useValue: { getCodelistEntryByValue: codelistLookup },
        },
        { provide: MatSnackBar, useValue: { open: vi.fn() } },
      ],
    });
    service = TestBed.inject(KeywordAnalysis);
  });

  afterEach(() => {
    vi.useRealTimers();
    TestBed.resetTestingModule();
  });

  it("keeps priority order and trims inputs when the first source succeeds", async () => {
    httpGet.mockReturnValue(of([{ label: "Wald" }]));

    const result = await service.analyzeKeywords(
      [" Wald ", "  "],
      [gemet, umthes, FREE_THESAURUS],
      form,
    );

    expect(result.outcomes).toHaveLength(1);
    expect(result.outcomes[0].input).toBe("Wald");
    expect(result.outcomes[0].result?.thesaurus.id).toBe("gemet");
    expect(result.failedThesauri).toEqual([]);
    expect(httpGet).toHaveBeenCalledTimes(1);
  });

  it("continues to UMTHES when GEMET returns an HTTP failure", async () => {
    httpGet.mockImplementation((url: string) =>
      url.includes("/gemet?")
        ? throwError(() => new HttpErrorResponse({ status: 503 }))
        : of([{ label: "Wald" }]),
    );

    const result = await service.analyzeKeywords(
      ["Wald"],
      [gemet, umthes, FREE_THESAURUS],
      form,
    );

    expect(result.outcomes[0].result?.thesaurus.id).toBe("umthes");
    expect(result.outcomes[0].failedThesauri).toEqual([
      { id: "gemet", label: "GEMET" },
    ]);
    expect(result.failedThesauri).toEqual([{ id: "gemet", label: "GEMET" }]);
    expect(httpGet).toHaveBeenCalledTimes(2);
  });

  it("continues past multiple failed services to codelist and free fallback", async () => {
    httpGet.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 503 })),
    );
    codelistLookup.mockImplementation((_id: string, value: string) =>
      value === "Found" ? { id: "17", fields: { de: "Found" } } : undefined,
    );

    const result = await service.analyzeKeywords(
      ["Found", "Other"],
      [gemet, umthes, codelist, FREE_THESAURUS],
      form,
    );

    expect(
      result.outcomes.map((outcome) => outcome.result?.thesaurus.id),
    ).toEqual(["local", "free"]);
    expect(result.outcomes[1].result?.value).toEqual({ label: "Other" });
    expect(result.failedThesauri).toEqual([
      { id: "gemet", label: "GEMET" },
      { id: "umthes", label: "Umthes-Schlagworte" },
    ]);
  });

  it("retains ordered partial results and scopes failures to affected inputs", async () => {
    httpGet.mockImplementation((url: string) =>
      url.includes("q=Outage")
        ? throwError(() => new HttpErrorResponse({ status: 503 }))
        : of([{ label: "Reachable" }]),
    );

    const result = await service.analyzeKeywords(
      ["Outage", "Reachable"],
      [gemet, FREE_THESAURUS],
      form,
    );

    expect(result.outcomes.map((outcome) => outcome.input)).toEqual([
      "Outage",
      "Reachable",
    ]);
    expect(
      result.outcomes.map((outcome) => outcome.result?.thesaurus.id),
    ).toEqual(["free", "gemet"]);
    expect(result.outcomes[0].failedThesauri).toEqual([
      { id: "gemet", label: "GEMET" },
    ]);
    expect(result.outcomes[1].failedThesauri).toEqual([]);
    expect(result.failedThesauri).toEqual([{ id: "gemet", label: "GEMET" }]);
  });

  it("does not contact disabled thesauri", async () => {
    const disabled = {
      ...gemet,
      isEnabled: () => false,
    };
    httpGet.mockReturnValue(of([{ label: "Wald" }]));

    const result = await service.analyzeKeywords(
      ["Wald"],
      [disabled, umthes, FREE_THESAURUS],
      form,
    );

    expect(result.outcomes[0].result?.thesaurus.id).toBe("umthes");
    expect(httpGet).toHaveBeenCalledTimes(1);
    expect(httpGet.mock.calls[0][0]).toContain("/umthes?");
  });

  it("isolates concurrent failures and contacts the source again on retry", async () => {
    let retryRequests = 0;
    httpGet.mockImplementation((url: string) => {
      if (url.includes("q=Retry")) {
        retryRequests++;
        return retryRequests === 1
          ? throwError(() => new HttpErrorResponse({ status: 503 }))
          : of([{ label: "Retry" }]);
      }
      return of([{ label: "Concurrent" }]);
    });

    const [failed, concurrent] = await Promise.all([
      service.analyzeKeywords(["Retry"], [gemet, FREE_THESAURUS], form),
      service.analyzeKeywords(["Concurrent"], [gemet, FREE_THESAURUS], form),
    ]);
    const retried = await service.analyzeKeywords(
      ["Retry"],
      [gemet, FREE_THESAURUS],
      form,
    );

    expect(failed.failedThesauri).toEqual([{ id: "gemet", label: "GEMET" }]);
    expect(concurrent.failedThesauri).toEqual([]);
    expect(retried.failedThesauri).toEqual([]);
    expect(retried.outcomes[0].result?.thesaurus.id).toBe("gemet");
    expect(retryRequests).toBe(2);
  });

  it("falls back after the complete external lookup deadline", async () => {
    vi.useFakeTimers();
    httpGet.mockReturnValue(NEVER);

    const pending = service.analyzeKeywords(
      ["Wald"],
      [gemet, FREE_THESAURUS],
      form,
    );
    await vi.advanceTimersByTimeAsync(EXTERNAL_THESAURUS_LOOKUP_DEADLINE_MS);
    const result = await pending;

    expect(result.outcomes[0].result?.thesaurus.id).toBe("free");
    expect(result.failedThesauri).toEqual([{ id: "gemet", label: "GEMET" }]);
  });

  it("moves to the next thesaurus after the per-request timeout", async () => {
    vi.useFakeTimers();
    httpGet.mockImplementation((url: string) =>
      url.includes("/gemet?") ? NEVER : of([{ label: "Wald" }]),
    );

    const pending = service.analyzeKeywords(
      ["Wald"],
      [gemet, umthes, FREE_THESAURUS],
      form,
    );
    await vi.advanceTimersByTimeAsync(EXTERNAL_THESAURUS_REQUEST_TIMEOUT_MS);
    const result = await pending;

    expect(result.outcomes[0].result?.thesaurus.id).toBe("umthes");
    expect(result.failedThesauri).toEqual([{ id: "gemet", label: "GEMET" }]);
  });

  it("bounds the total wait for several hanging thesauri by the analysis deadline", async () => {
    vi.useFakeTimers();
    httpGet.mockReturnValue(NEVER);
    const third = externalThesaurus("third", "Third");
    const fourth = externalThesaurus("fourth", "Fourth");

    let settled = false;
    const pending = service
      .analyzeKeywords(
        ["Wald", "Boden"],
        [gemet, umthes, third, fourth, FREE_THESAURUS],
        form,
      )
      .finally(() => (settled = true));
    await vi.advanceTimersByTimeAsync(EXTERNAL_THESAURUS_LOOKUP_DEADLINE_MS);
    expect(settled).toBe(true);
    const result = await pending;

    expect(
      result.outcomes.map((outcome) => outcome.result?.thesaurus.id),
    ).toEqual(["free", "free"]);
    expect(result.failedThesauri).toEqual([
      { id: "gemet", label: "GEMET" },
      { id: "umthes", label: "Umthes-Schlagworte" },
      { id: "third", label: "Third" },
      { id: "fourth", label: "Fourth" },
    ]);
    // the fourth thesaurus is skipped after the deadline instead of being requested
    expect(
      httpGet.mock.calls.filter(([url]) => url.includes("/fourth?")),
    ).toHaveLength(0);
  });

  it("fails loudly if the free keyword thesaurus is missing", async () => {
    httpGet.mockReturnValue(of([]));

    await expect(
      service.analyzeKeywords(["Unknown"], [gemet], form),
    ).rejects.toThrow("free keyword thesaurus");
  });

  it("propagates unexpected application errors", async () => {
    httpGet.mockReturnValue(throwError(() => new Error("Unexpected failure")));

    await expect(
      service.analyzeKeywords(["Wald"], [gemet, FREE_THESAURUS], form),
    ).rejects.toThrow("Unexpected failure");
  });
});

function externalThesaurus(id: string, label: string): Thesaurus {
  return { id, label, type: "external", modelPath: `keywords.${id}` };
}
