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
import { TestBed } from "@angular/core/testing";
import { OverlayContainer } from "@angular/cdk/overlay";
import {
  MAT_SNACK_BAR_DATA,
  MatSnackBar,
  MatSnackBarModule,
  MatSnackBarRef,
} from "@angular/material/snack-bar";
import { afterEach, describe, expect, it, vi } from "vitest";
import { ThesaurusReportComponent } from "./thesaurus-report.component";
import { FREE_THESAURUS } from "../utils/keywords";

describe("ThesaurusReportComponent", () => {
  afterEach(() => TestBed.resetTestingModule());

  it("shows successful assignments and an accessible warning naming failed sources", () => {
    TestBed.configureTestingModule({
      imports: [ThesaurusReportComponent],
      providers: [
        {
          provide: MAT_SNACK_BAR_DATA,
          useValue: {
            outcomes: [
              {
                input: "Wald",
                result: {
                  thesaurus: FREE_THESAURUS,
                  value: { label: "Wald" },
                  label: "Wald",
                  found: true,
                },
                failedThesauri: [{ id: "gemet", label: "GEMET" }],
              },
            ],
            failedThesauri: [{ id: "gemet", label: "GEMET" }],
          },
        },
        { provide: MatSnackBarRef, useValue: { dismissWithAction: vi.fn() } },
      ],
    });

    const fixture = TestBed.createComponent(ThesaurusReportComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(
      "Freie Schlagworte: Wald",
    );
    const warning = fixture.nativeElement.querySelector(".warning-message");
    expect(warning.textContent).toContain("GEMET");
    expect(warning.textContent).toContain("unvollständig");
    expect(warning.hasAttribute("aria-live")).toBe(false);
    expect(warning.hasAttribute("role")).toBe(false);
    // the warning belongs to the report text, not beside it
    expect(warning.parentElement.textContent).toContain(
      "Die Schlagwörter wurden zugeordnet.",
    );
    expect(fixture.nativeElement.querySelector("mat-icon").textContent).toBe(
      "warning",
    );
  });

  it("does not show an outage warning for a complete analysis", () => {
    TestBed.configureTestingModule({
      imports: [ThesaurusReportComponent],
      providers: [
        {
          provide: MAT_SNACK_BAR_DATA,
          useValue: { outcomes: [], failedThesauri: [] },
        },
        { provide: MatSnackBarRef, useValue: { dismissWithAction: vi.fn() } },
      ],
    });

    const fixture = TestBed.createComponent(ThesaurusReportComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector(".warning-message")).toBeNull();
    expect(fixture.nativeElement.querySelector("mat-icon").textContent).toBe(
      "check_circle_outline",
    );
  });

  it("does not make Material move snackbar content into a nested live region", async () => {
    TestBed.configureTestingModule({
      imports: [MatSnackBarModule, ThesaurusReportComponent],
    });
    const snackBar = TestBed.inject(MatSnackBar);
    const overlayContainer = TestBed.inject(OverlayContainer);
    const unavailable = [{ id: "gemet", label: "GEMET" }];
    const ref = snackBar.openFromComponent(ThesaurusReportComponent, {
      duration: 0,
      data: { outcomes: [], failedThesauri: unavailable },
      announcementMessage: "GEMET ist nicht verfügbar.",
      politeness: "assertive",
    });

    await new Promise((resolve) => setTimeout(resolve, 1100));

    const overlay = overlayContainer.getContainerElement();
    const warning = overlay.querySelector(".warning-message");
    const liveRegion = overlay.querySelector("[aria-live]");
    expect(warning?.textContent).toContain("GEMET");
    expect(warning?.hasAttribute("aria-live")).toBe(false);
    expect(liveRegion?.contains(warning)).toBe(true);
    ref.dismiss();
  });
});
