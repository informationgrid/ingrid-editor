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
import { inject, Injectable } from "@angular/core";
import { MatDialog } from "@angular/material/dialog";
import { FormToolbarService } from "../../../../+form/form-shared/toolbar/form-toolbar.service";
import { ConfigService } from "../../../../services/config/config.service";
import { DocEventsService } from "../../../../services/event/doc-events.service";
import { PluginService } from "../../../../services/plugin/plugin.service";
import { Plugin } from "../../plugin";
import { GuidedDatasetCreationDialogComponent } from "./guided-dataset-creation-dialog/guided-dataset-creation-dialog.component";

@Injectable()
export class GuidedDatasetCreationPlugin extends Plugin {
  id = "plugin.guided.dataset.creation";
  name = "Geführte Erfassung mit KI";
  description =
    "Fügt einen Button hinzu, mit dem neue Datensätze mit Unterstützung durch KI erfasst werden können. Voraussetzung ist eine vollständige KI-Konfiguration. Um diese zu bearbeiten, muss zusätzlich der „KI-Assistent“ aktiviert sein.";
  group = "Künstliche Intelligenz (Beta)";
  defaultActive = false;
  hideInAddress = true;

  private readonly buttonId = "toolBtnGuidedDatasetCreation";
  private readonly eventId = "GUIDED_DATASET_CREATION";

  private configService = inject(ConfigService);
  private toolbarService = inject(FormToolbarService);
  private docEvents = inject(DocEventsService);
  private dialog = inject(MatDialog);

  constructor() {
    super();
    inject(PluginService).registerPlugin(this);
  }

  registerForm() {
    super.registerForm();

    this.toolbarService.addButton({
      type: "button",
      id: this.buttonId,
      tooltip: this.name,
      matIconVariable: "post_add",
      eventId: this.eventId,
      // right after the preview button and before the next separator
      pos: 25,
      active: this.canCreateDataset(),
    });

    this.formSubscriptions.push(
      this.docEvents.onEvent(this.eventId).subscribe(() => this.openDialog()),
    );
  }

  unregisterForm() {
    super.unregisterForm();

    if (this.isActive()) {
      this.toolbarService.removeButton(this.buttonId);
    }
  }

  private canCreateDataset(): boolean {
    return (
      this.configService.hasCatAdminRights() ||
      this.configService.hasPermission("can_create_dataset")
    );
  }

  private openDialog() {
    this.dialog.open(GuidedDatasetCreationDialogComponent, {
      // fixed width, so that the size does not depend on the content of a step
      width: "900px",
      maxWidth: "90vw",
      disableClose: true,
    });
  }
}
