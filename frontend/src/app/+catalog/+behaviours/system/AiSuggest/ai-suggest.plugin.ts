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
import { PluginService } from "../../../../services/plugin/plugin.service";
import { Plugin } from "../../plugin";

/**
 * Enables the AI suggestions of single form fields. The suggest button itself
 * is rendered by the "ai-suggest" formly wrapper, which checks if this plugin
 * is active.
 */
@Injectable()
export class AiSuggestPlugin extends Plugin {
  id = "plugin.ai.suggest";
  name = "KI-Vorschläge für Felder";
  description =
    "Fügt einzelnen Feldern einen Button hinzu, mit dem Vorschläge der KI für den Feldinhalt abgerufen und übernommen werden können. Voraussetzung ist eine vollständige KI-Konfiguration. Um diese zu bearbeiten, muss zusätzlich der „KI-Assistent“ aktiviert sein.";
  group = "Künstliche Intelligenz (Beta)";
  defaultActive = false;
  hideInAddress = true;

  constructor() {
    super();
    inject(PluginService).registerPlugin(this);
  }
}
