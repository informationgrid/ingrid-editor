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
import { ChangeDetectionStrategy, Component } from "@angular/core";
import { HintLoadingViewComponent } from "../../../../../../../shared/hint-loading-view/hint-loading-view.component";

@Component({
  selector: "ige-processing-step",
  templateUrl: "./processing-step.component.html",
  styleUrl: "./processing-step.component.scss",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [HintLoadingViewComponent],
})
export class ProcessingStepComponent {
  readonly loadingHints = [
    "Ihre Quellen werden übertragen...",
    "Ihre Quellen werden durch die KI analysiert...",
    "Bitte haben Sie etwas Geduld...",
  ];
}
