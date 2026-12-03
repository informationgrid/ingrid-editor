/*
 * ==================================================
 * Copyright (C) 2026 wemove digital solutions GmbH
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
import { LogResultComponent } from "./log-result.component";
import { LogResult } from "../index.service";

describe("LogResultComponent", () => {
  function render(startTime: unknown, endTime: unknown) {
    const fixture = TestBed.createComponent(LogResultComponent);
    fixture.componentRef.setInput("log", {
      startTime,
      endTime,
      targets: [],
    } as LogResult);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it("shows the duration below the end time, including runs longer than a day", () => {
    const element = render("2026-01-01T00:00:00Z", "2026-01-02T01:23:45Z");
    const labels = element.querySelectorAll(".date-label");
    expect(Array.from(labels, (label) => label.textContent)).toEqual([
      "Startzeit:",
      "Endzeit:",
      "Dauer:",
    ]);
    expect(labels[2].nextElementSibling?.textContent).toBe("25 h 23 min 45 s");
  });

  it("shows zero duration", () => {
    const time = new Date("2026-01-01T00:00:00Z");
    const labels = render(time, time).querySelectorAll(".date-label");
    expect(labels[2].textContent).toBe("Dauer:");
    expect(labels[2].nextElementSibling?.textContent).toBe("0 h 0 min 0 s");
  });

  it("does not show a duration for an unfinished run", () => {
    expect(render("2026-01-01T00:00:00Z", null).textContent).not.toContain(
      "Dauer:",
    );
  });

  it("preserves target elements when refreshed progress arrives", () => {
    const fixture = TestBed.createComponent(LogResultComponent);
    const target = {
      name: "search",
      numDocuments: 10,
      numAddresses: 0,
      progressDocuments: 1,
      progressAddresses: 0,
      numSkipped: 0,
    };
    const log = { startTime: new Date(), targets: [target] } as LogResult;
    fixture.componentRef.setInput("log", log);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    const original = element.querySelector(".target-title");

    fixture.componentRef.setInput("log", {
      ...log,
      targets: [{ ...target, progressDocuments: 2 }],
    });
    fixture.detectChanges();

    expect(element.querySelector(".target-title")).toBe(original);
    expect(element.querySelector(".progress-hint")?.textContent).toContain("2");
  });
});
