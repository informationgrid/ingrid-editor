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
  inject,
  OnInit,
} from "@angular/core";
import {
  MAT_SNACK_BAR_DATA,
  MatSnackBarAction,
  MatSnackBarActions,
  MatSnackBarRef,
} from "@angular/material/snack-bar";
import { groupBy } from "../../../app/shared/utils";
import { MatIcon } from "@angular/material/icon";
import { MatButton } from "@angular/material/button";
import { ThesaurusResult } from "./thesaurus-result";
import {
  getUnavailableThesaurusWarning,
  KeywordAnalysisResult,
} from "../utils/keywords";

@Component({
  template: `
    <div class="display-flex flex-row">
      @if (unavailableWarning) {
        <mat-icon aria-hidden="true" style="margin-right: 12px; flex-shrink: 0"
          >warning</mat-icon
        >
      } @else {
        <mat-icon
          class="success-color"
          style="margin-right: 12px; flex-shrink: 0"
          >check_circle_outline</mat-icon
        >
      }
      <span
        >Die Schlagwörter wurden zugeordnet.
        @for (item of report; track item) {
          <div>
            {{ item }}
          </div>
        }
        @if (unavailableWarning) {
          <div class="warning-message" style="margin-top: 12px">
            {{ unavailableWarning }}
          </div>
        }
      </span>
      <span matSnackBarActions>
        <button
          mat-button
          matSnackBarAction
          (click)="snackBarRef.dismissWithAction()"
        >
          Ok
        </button>
      </span>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [MatIcon, MatSnackBarActions, MatButton, MatSnackBarAction],
})
export class ThesaurusReportComponent implements OnInit {
  snackBarRef = inject(MatSnackBarRef);
  private data: KeywordAnalysisResult = inject(MAT_SNACK_BAR_DATA);
  report: string[];
  unavailableWarning: string | null;

  ngOnInit(): void {
    const assignments = this.data.outcomes.map((outcome) => outcome.result);
    const groupedByThesaurus = groupBy(
      assignments,
      (item) => item.thesaurus.label,
    );

    this.report = Object.keys(groupedByThesaurus)
      .filter((key) => groupedByThesaurus[key].length > 0)
      .map((key) => {
        const report = groupedByThesaurus[key]
          .map(
            (item: ThesaurusResult) =>
              `${item.label}${
                item.alreadyExists ? " (bereits vorhanden)" : ""
              }`,
          )
          .join(", ");
        return `${key}: ${report}`;
      });
    this.unavailableWarning = this.data.failedThesauri.length
      ? getUnavailableThesaurusWarning(this.data.failedThesauri)
      : null;
  }
}
