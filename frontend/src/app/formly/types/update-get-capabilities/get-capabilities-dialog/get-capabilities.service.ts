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
import { HttpClient } from "@angular/common/http";
import { ConfigService } from "../../../../services/config/config.service";
import {
  DocumentService,
  SaveOptions,
} from "../../../../services/document/document.service";
import { IgeDocument } from "../../../../models/ige-document";
import {
  docReferenceTemplate,
  DocumentReference,
} from "../../document-reference-type/document-reference-type.component";
import {
  Address,
  CoupledResource,
  GetCapabilitiesAnalysis,
  Location,
  Operation,
  TimeReference,
  Url,
} from "./get-capabilities.model";
import { CodelistEntry } from "../../../../store/codelist/codelist.model";
import { lastValueFrom } from "rxjs";
import {
  FREE_THESAURUS,
  KeywordAnalysis,
  KeywordAnalysisResult,
  Thesaurus,
  UnavailableThesaurus,
} from "../../../../../profiles/ingrid/utils/keywords";
import { CodelistStore } from "../../../../store/codelist/codelist.store";
import { GeoServiceDoctype } from "../../../../../profiles/ingrid/doctypes/geo-service.doctype";
import { GeoDatasetDoctype } from "../../../../../profiles/ingrid/doctypes/geo-dataset.doctype";
import { FormArray, FormControl, FormGroup } from "@angular/forms";

@Injectable({
  providedIn: "root",
})
export class GetCapabilitiesService {
  private codelistStore = inject(CodelistStore);

  private backendUrl: string;

  private geoserviceThesauri: Thesaurus[];
  private geodatasetThesauri: Thesaurus[];

  constructor(
    private http: HttpClient,
    configService: ConfigService,
    private documentService: DocumentService,
    private keywordAnalysis: KeywordAnalysis,
  ) {
    configService.$userInfo.subscribe(
      () => (this.backendUrl = configService.getConfiguration().backendUrl),
    );
    // FIXME possible not the intended ones if profile specific
    this.geoserviceThesauri = new GeoServiceDoctype().keywordThesauri;
    this.geodatasetThesauri = new GeoDatasetDoctype().keywordThesauri;
  }

  analyze(url: string, username?: string, password?: string) {
    return this.http.post<GetCapabilitiesAnalysis>(
      this.backendUrl + "getCapabilities/analyzeGetCapabilities",
      { url, username, password },
    );
  }

  async applyChangesToModel(
    model: any,
    values: GetCapabilitiesAnalysis,
    parentFolder: number,
    form?: FormGroup | FormArray,
  ) {
    const urlReferences: Url[] = [];
    const unavailableThesauri = new Map<string, UnavailableThesaurus>();
    for (const [key, value] of Object.entries(values)) {
      if (key === "title") model.title = value;
      if (key === "description") model.description = value;
      if (key === "versions") model.service.version = value;
      if (key === "fees") model.resource.useConstraints = [{ title: value }];
      if (key === "accessConstraints") model.resource.accessConstraints = value;
      if (key === "onlineResources") urlReferences.push(...value);
      if (key === "dataServiceType") model.service.type = { key: value };
      if (key === "keywords") {
        await this.addKeywordsToModel(
          value,
          model,
          this.geoserviceThesauri,
          unavailableThesauri,
          form,
        );
      }
      if (key === "address")
        model.pointOfContact = await this.handleAddress(
          value,
          values.addressParent,
        );
      if (key === "boundingBoxes")
        model.spatial.references = this.mapBoundingBox(value);
      if (key === "conformities")
        model.conformanceResult = this.mapConformities(value);
      if (key === "coupledResources") {
        model.service.coupledResources = await this.handleCoupledResources(
          value,
          parentFolder,
          unavailableThesauri,
        );
        if (value?.length > 0) {
          model.service.couplingType = {
            key: "tight",
          };
        }
      }
      if (key === "operations") {
        const serviceTypeKey =
          values.dataServiceType ?? model.service?.type?.key;
        model.service.operations = this.mapOperations(value, serviceTypeKey);
      }
      if (key === "resourceLocators") urlReferences.push(...value);
      if (key === "serviceType") {
        model.service.classification = this.mapClassification(value);
        if (value === "WCS") model.service.explanation = "WCS Service";
      }

      if (key === "timeReference") model.temporal.event = this.mapEvents(value);
      if (key === "timeSpan")
        model.temporal = {
          ...model.temporal,
          ...this.mapTimeSpan(value),
        };
      if (key === "spatialReferenceSystems")
        model.spatial.spatialSystems = this.mapSpatialReferenceSystems(value);
    }

    if (urlReferences.length > 0) {
      model.references = urlReferences;
    }

    this.handleDefaultTemporalEvent(model);
    return Array.from(unavailableThesauri.values());
  }

  private async addKeywordsToModel(
    value: string[],
    model: any,
    keywordTheasuri: Thesaurus[],
    unavailableThesauri: Map<string, UnavailableThesaurus>,
    form?: FormGroup | FormArray,
  ) {
    // new documents do not have form yet, so we create a minimal form from the model for isEnabled validation
    const analysisForm = form ?? this.createFormFromModel(model);
    let analysis: KeywordAnalysisResult;
    try {
      analysis = await this.keywordAnalysis.analyzeKeywords(
        value,
        keywordTheasuri,
        analysisForm,
      );
    } catch (error) {
      // Do not abort the whole import because of the keyword analysis: keep the
      // keywords as free keywords and report every thesaurus as unchecked.
      console.error(
        "Error analyzing keywords. Adding keywords to free:",
        error,
      );
      keywordTheasuri
        .filter((thesaurus) => thesaurus.type !== "free")
        .forEach((thesaurus) =>
          unavailableThesauri.set(thesaurus.id, {
            id: thesaurus.id,
            label: thesaurus.label,
          }),
        );
      value
        .map((keyword) => keyword?.trim())
        .filter((keyword) => keyword)
        .forEach((keyword) =>
          this.pushToModelPath(model, FREE_THESAURUS.modelPath, {
            label: keyword,
          }),
        );
      return;
    }
    analysis.failedThesauri.forEach((thesaurus) =>
      unavailableThesauri.set(thesaurus.id, thesaurus),
    );
    analysis.outcomes.forEach(({ result }) =>
      this.pushToModelPath(model, result.thesaurus.modelPath, result.value),
    );
  }

  private pushToModelPath(model: any, modelPath: string, value: any) {
    const keys = modelPath.split(".");
    let target = model;
    for (let i = 0; i < keys.length - 1; i++) {
      if (!target[keys[i]]) target[keys[i]] = {};
      target = target[keys[i]];
    }
    const lastKey = keys[keys.length - 1];
    if (!target[lastKey]) target[lastKey] = [];
    target[lastKey].push(value);
  }

  /**
   * Creates the minimal form needed by the Ingrid thesaurus `isEnabled`
   * predicates while a newly created document has no Formly form yet.
   * This is intentionally not a complete document form; when an `isEnabled`
   * predicate starts reading another path, that path must be added here.
   */
  private createFormFromModel(model: any): FormGroup {
    // currently supports mobilithek and inspire keywords

    const keywords = new FormGroup({});
    if (model?.keywords && "mobilithek" in model.keywords) {
      keywords.addControl(
        "mobilithek",
        new FormControl(model.keywords.mobilithek),
      );
    }

    return new FormGroup({
      themes: new FormControl(model?.themes),
      properties: new FormGroup({
        isInspireIdentified: new FormControl(
          model?.properties?.isInspireIdentified,
        ),
      }),
      keywords,
    });
  }

  private handleDefaultTemporalEvent(model: any) {
    if (!model.temporal.event?.created) {
      if (!model.temporal.event) model.temporal.event = {};
      model.temporal.event.created = new Date();
    }
  }

  private mapBoundingBox(bboxes: Location[]): any {
    return bboxes.map((box) => {
      return box.latitude1 === null
        ? {
            type: "free",
            title: box.name,
            value: null,
          }
        : {
            type: "free",
            title: box.name,
            value: {
              lat1: box.latitude1,
              lon1: box.longitude1,
              lat2: box.latitude2,
              lon2: box.longitude2,
            },
          };
    });
  }

  private mapOperations(operations: Operation[], serviceTypeKey?: string) {
    const codelistId =
      GeoServiceDoctype.mapServiceTypeToOperationNameCodelist[
        serviceTypeKey ?? ""
      ] ?? "5110";
    return operations.map((op) => {
      return {
        name: {
          key: op.name.key,
          value: op.name.value,
          _codelistId: codelistId,
        },
        methodCall: op.addressList[0],
      };
    });
  }

  private mapSpatialReferenceSystems(value: any) {
    return value.map((item: any) => {
      return item.key !== null ? { key: item.key } : item;
    });
  }

  private mapClassification(value: any) {
    switch (value) {
      case "CSW":
        return [{ key: "207" }];
      case "WMS":
        return [{ key: "202" }];
      case "WFS":
        return [{ key: "201" }];
      case "WCS":
        return [{ key: "203" }];
      case "WCTS":
        return [];
    }
  }

  private mapEvents(value: any[]) {
    return {
      created: value.find((item) => item.type === "1")?.date,
      firstPublished: value.find((item) => item.type === "2")?.date,
      lastModified: value.find((item) => item.type === "3")?.date,
    };
  }

  private mapConformities(value: any[]) {
    return value.map((item) => {
      const entry: CodelistEntry = this.codelistStore.getCodelistEntryByValue(
        "6005",
        item.specification,
        "iso",
      );
      const spec = entry
        ? { key: entry.id }
        : { key: null, value: item.specification };
      return {
        pass: { key: `${item.level}` },
        specification: spec,
        publicationDate: this.getPublicationDate(entry, item),
        isInspire: entry !== null && entry !== undefined,
      };
    });
  }

  private async handleCoupledResources(
    resources: CoupledResource[],
    parent: number,
    unavailableThesauri: Map<string, UnavailableThesaurus>,
  ): Promise<DocumentReference[]> {
    const res = resources.map(async (resource) => {
      let uuid = resource.uuid;
      if (!resource.exists) {
        const doc = await this.mapCoupledResource(
          resource,
          unavailableThesauri,
        );
        const savedDoc = this.documentService.save(
          SaveOptions.createNewDocument(
            doc as any, // TODO AW: we should save a document without metadata, so cleanup IgeDocument
            "InGridGeoDataset",
            parent,
            null,
            null,
            true,
            uuid,
          ),
        );
        const newDoc = await lastValueFrom(savedDoc);
        return <DocumentReference>{
          ...docReferenceTemplate,
          uuid: newDoc.metadata.uuid,
        };
      }
      return <DocumentReference>{
        ...docReferenceTemplate,
        uuid: uuid,
      };
    });
    return await Promise.all(res);
  }

  private async mapCoupledResource(
    resource: CoupledResource,
    unavailableThesauri: Map<string, UnavailableThesaurus>,
  ): Promise<Partial<IgeDocument>> {
    const doc = {
      title: resource.title,
      description: resource.description,
      identifier: resource.objectIdentifier,
      keywords: {
        gemet: [],
        umthes: [],
        free: [],
      },
      themes: [],
      spatial: {
        references: resource.spatialReferences.map((item) => {
          return {
            type: "free",
            title: item.name,
            value: {
              lat1: item.latitude1,
              lat2: item.latitude2,
              lon1: item.longitude1,
              lon2: item.longitude2,
            },
          };
        }),
        spatialSystems: resource.spatialSystems.map((item) => {
          if (item.key === null) return item;
          else return { key: item.key };
        }),
      },
    };
    await this.addKeywordsToModel(
      resource.keywords,
      doc,
      this.geodatasetThesauri,
      unavailableThesauri,
    );
    return doc;
  }

  private async handleAddress(value: Address, addressParent: number) {
    const type =
      value.firstName || value.lastName
        ? "InGridPersonDoc"
        : "InGridOrganisationDoc";

    const contact = [];
    if (value.email)
      contact.push({
        type: {
          key: "3",
        },
        connection: value.email,
      });

    if (value.phone)
      contact.push({
        type: {
          key: "1",
        },
        connection: value.phone,
      });

    const state =
      !value.state?.key && !value.state?.value
        ? null
        : {
            key: value.state.key,
            value: value.state.value,
          };
    const country = !value.country?.key ? null : { key: value.country.key };

    const address: any = {
      firstName: value.firstName,
      lastName: value.lastName,
      organization: value.organization,
      publishArea: {
        key: "1",
      },
      contact: contact,
      address: {
        street: value.street,
        "zip-code": value.postcode,
        city: value.city,
        administrativeArea: state,
        country: country,
      },
    };

    if (value.exists) {
      return [{ ref: value.uuid, type: { key: "1" } }];
    }

    const result = this.documentService.save(
      SaveOptions.createNewDocument(
        address,
        type,
        addressParent,
        true,
        null,
        true,
        value.uuid,
      ),
    );
    const newAddress = await lastValueFrom(result);
    return [{ ref: newAddress.metadata.uuid, type: { key: "1" } }];
  }

  private mapTimeSpan(value: TimeReference): any {
    const template: any = {
      data: {
        type: "range",
      },
    };

    if (value.from && value.to) {
      template.data.resourceRange = {
        start: new Date(value.from),
        end: new Date(value.to),
      };
      template.data.intervalFrom = "date";
      template.data.intervalTo = "date";
    } else if (value.to) {
      template.resourceDate = new Date(value.to);
      template.data.intervalFrom = "not-available";
      template.data.intervalTo = "date";
    } else if (value.from) {
      template.resourceDate = new Date(value.from);
      template.data.intervalFrom = "date";
      template.data.intervalTo = "not-available";
    }

    return template;
  }

  private getPublicationDate(entry: CodelistEntry, item: any) {
    if (!entry) {
      if (item.publishDate) return item.publishDate;
      return null;
    }

    const dateParts = entry.data.split("-");
    return new Date(+dateParts[0], +dateParts[1] - 1, +dateParts[2]);
  }
}
