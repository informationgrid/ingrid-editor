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
import { FormlyFieldConfig } from "@ngx-formly/core";
import { FormFieldHelper } from "../../../profiles/form-field-helper";
import { Injectable } from "@angular/core";
import { FormControl } from "@angular/forms";

@Injectable({ providedIn: "root" })
export class ConnectionForm extends FormFieldHelper {
  fields(canRemoveFn): FormlyFieldConfig[] {
    return [
      this.addRepeat("connections", "", {
        wrappers: [],
        hasExtendedGap: true,
        showBorder: true,
        canRemove: canRemoveFn,
        menuOptions: [
          {
            key: "ibus",
            value: "iBus",
            fields: {
              fieldGroup: [...this.addFieldsForIBus()],
            },
          },
          {
            key: "elastic",
            value: "Elasticsearch",
            fields: {
              fieldGroup: [...this.addFieldsForElastic()],
            },
          },
          {
            key: "cswt",
            value: "CSW-T",
            fields: {
              fieldGroup: [...this.addFieldsForCSWT()],
            },
          },
          {
            key: "directus",
            value: "Directus Push-Schnittstelle",
            fields: {
              fieldGroup: [...this.addFieldsForDirectus()],
            },
          },
        ],
      }),
    ];
  }

  private addFieldsForIBus() {
    return [
      { key: "_type" },
      { key: "id" },
      this.addInputInline("name", "Name", {
        className: "white-bg url",
        required: true,
        updateOn: "change",
        validators: {
          validation: ["valid_es_alias"],
        },
      }),
      this.addGroupSimple(
        null,
        [
          this.addInputInline("ip", "IP", {
            className: "flex-1 white-bg ip",
            required: true,
            updateOn: "change",
            validators: {
              validation: ["valid_es_alias"],
            },
          }),
          this.addInputInline("port", "Port", {
            className: "flex-1 white-bg port",
            required: true,
            type: "number",
            defaultValue: 9900,
            updateOn: "change",
          }),
        ],
        {
          fieldGroupClassName: "flex-row gap-6",
        },
      ),
    ];
  }
  private addFieldsForElastic() {
    return [
      { key: "_type" },
      { key: "id" },
      this.addInputInline("name", "Name", {
        className: "white-bg url",
        required: true,
        updateOn: "change",
        validators: {
          validation: ["valid_es_alias"],
        },
      }),
      this.addRepeatList("hosts", "Hosts", {
        required: true,
        asSimpleValues: true,
        placeholder: "<IP>:<PORT>",
        hint: "Ein Host besteht aus IP-Adresse und Port, z.B. localhost:9200",
        validators: {
          hostAndPort: {
            expression: (ctrl: FormControl) => {
              return ctrl.value.every((item) => {
                const splitted = item.split(":");
                if (splitted.length === 2 && !isNaN(splitted[1])) return true;
              });
            },
            message: "Der Host muss aus <IP>:<Port> bestehen",
          },
        },
      }),
      this.addCheckboxInline("https", "verwende HTTPS", {
        expressions: {
          "props.label": (field: FormlyFieldConfig) =>
            field.model.https
              ? 'HTTPS (Zertifikat \"/elasticsearch-ca.pem\" muss vorhanden sein)'
              : "HTTPS",
        },
      }),
      this.addCheckboxInline("isSecure", "ist abgesichert"),
      this.addGroupSimple(
        null,
        [
          this.addInputInline("username", "Benutzername", {
            className: "flex-1 white-bg ip",
            required: true,
            updateOn: "change",
          }),
          this.addInputInline("password", "Passwort", {
            className: "flex-1 white-bg port",
            required: true,
            updateOn: "change",
            type: "password",
          }),
        ],
        {
          hideExpression: (field: FormlyFieldConfig) => !field.model.isSecure,
          fieldGroupClassName: "flex-row gap-6",
        },
      ),
    ];
  }
  private addFieldsForCSWT() {
    return [
      { key: "_type" },
      { key: "id" },
      this.addInputInline("name", "Name", {
        className: "white-bg url",
        required: true,
        updateOn: "change",
        validators: {
          validation: ["valid_es_alias"],
        },
      }),
      this.addInputInline("url", "URL", {
        className: "white-bg url",
        required: true,
        updateOn: "change",
        validators: {
          validation: ["urlAllowIpAlias"],
        },
      }),
      this.addCheckboxInline(
        "useCapabilities",
        "getCapabilities Dokument verwenden",
        {
          defaultValue: true,
        },
      ),
      this.addCheckboxInline("isSecure", "ist abgesichert"),
      this.addGroupSimple(
        null,
        [
          this.addInputInline("username", "Benutzername", {
            className: "flex-1 white-bg ip",
            required: true,
            updateOn: "change",
          }),
          this.addInputInline("password", "Passwort", {
            className: "flex-1 white-bg port",
            required: true,
            updateOn: "change",
            type: "password",
          }),
        ],
        {
          hideExpression: (field: FormlyFieldConfig) => !field.model.isSecure,
          fieldGroupClassName: "flex-row gap-6",
        },
      ),
    ];
  }
  private addFieldsForDirectus() {
    return [
      { key: "_type" },
      { key: "id" },
      this.addInputInline("name", "Name", {
        className: "white-bg url",
        required: true,
        updateOn: "change",
        validators: {
          validation: ["valid_es_alias"],
        },
      }),
      this.addInputInline("url", "URL", {
        className: "white-bg url",
        required: true,
        updateOn: "change",
        placeholder: "https://<host>/ingest/v1",
        validators: {
          validation: ["urlAllowIpAlias"],
        },
      }),
      this.addGroupSimple(
        null,
        [
          this.addInputInline("catalogId", "Katalog-ID", {
            className: "flex-1 white-bg",
            required: true,
            updateOn: "change",
          }),
          this.addInputInline("apiKey", "API-Key", {
            className: "flex-1 white-bg",
            required: true,
            updateOn: "change",
            type: "password",
          }),
        ],
        {
          fieldGroupClassName: "flex-row gap-6",
        },
      ),
    ];
  }
}
