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
import { BehaviorSubject, Observable } from "rxjs";
import {
  SelectOption,
  SelectOptionUi,
} from "../app/services/codelist/codelist.service";
import { HttpClient } from "@angular/common/http";
import { Component, inject, Signal } from "@angular/core";
import { TranslocoService } from "@jsverse/transloco";
import { getAriaLabelByField } from "../app/directives/aria-label.pipe";
import { AddButtonOptions } from "../app/shared/add-button/add-button.component";
import { TableProps } from "../app/formly/types/table/table-type.component";
import { LongTermFileStorageTreeStore } from "../app/store/tree/long-term-file-storage-tree.store";
import { DocumentTreeStore } from "../app/store/tree/document-tree.store";
import { ConfigService } from "../app/services/config/config.service";
import { RepeatListProps } from "../app/formly/types/repeat-list/repeat-list.component";
import { PagedSearchResult } from "../app/store/codelist/codelist.model";
import { SpatialLocationType } from "../app/formly/types/map/spatial-list/spatial-list.component";
import { ButtonTogglesProps } from "../app/formly/types/button-toggles-type/button-toggles-type.component";
import { CategorizedSelectProps } from "../app/formly/types/categorized-select/categorized-select.component";

export interface FieldConfigPosition {
  fieldConfig: FormlyFieldConfig[];
  index: number;
  field: FormlyFieldConfig;
}

export interface Options {
  id?: string;
  wrappers?: string[];
  className?: string;
  required?: boolean;
  defaultValue?: any;
  placeholder?: string;
  hasInlineContextHelp?: boolean;
  contextHelpId?: string;
  change?: (field, event) => void;
  remove?: (field, event) => void;
  expressions?: {
    hide?;
    "props.label"?;
    className?;
    defaultValue?;
    "props.required"?;
    "props.disabled"?;
    "props.minLength"?;
    "props.maxLength"?;
    "props.hintStart"?;
    "props.description"?;
    "props.placeholder"?;
  };
  hooks?: { onInit: (field) => void };
  buttonConfig?: { text: string; onClick: (buttonConfig, field) => void };
  hideInPreview?: boolean;
  validators?: {
    [x: string]:
      | {
          expression: any;
          message: string | ((a, b: FormlyFieldConfig) => string);
        }
      | string[];
  };
  asyncValidators?: any;
  resetOnHide?: boolean;
  hintStart?: string;
}

export interface DatePickerOptions extends Options {
  fieldLabel?: string;
  placeholder?: string;
  datepickerOptions?: any;
  validators?: any;
  suffix?: any;
  prefix?: any;
}

export interface RepeatOptions extends Options {
  menuOptions?: { key; value; fields }[];
  fieldGroupClassName?: string;
  fields?: FormlyFieldConfig[];
  validators?: { [x: string]: { expression: any; message: string } | string[] };
  // if true, the gap between repeats will be extended.
  hasExtendedGap?: boolean;
  showBorder?: boolean;
  addButtonTitle?: string;
  noDrag?: boolean;
  maxLength?: number;
  canRemove?: (model) => boolean;
}

export interface RepeatDetailListOptions extends Options {
  backendUrl?: string;
  fields?: FormlyFieldConfig[];
  _types?: AddButtonOptions[];
  validators?: {
    [x: string]:
      | {
          expression: any;
          message: string | ((_error: any, field: FormlyFieldConfig) => string);
        }
      | string[];
  };
  titleField?: string;
  infoText?: string;
  supportUpload?: boolean;
  supportLink?: boolean;
  enableFileUploadOverride?: boolean;
  enableFileUploadReuse?: boolean;
  enableFileUploadRename?: boolean;
  jsonTemplate?: object;
  viewComponent?: any;
}

export interface ExplanationTextOptions extends Options {
  explanation: string;
  buttonLink?: string;
}

export interface ButtonTogglesOptions extends Options, ButtonTogglesProps {}

export interface RepeatListOptions extends Options {
  fieldLabel?: string;
  placeholder?: string;
  codelistId?: string | BehaviorSubject<string>;
  asSelect?: boolean;
  showSearch?: boolean;
  fieldGroupClassName?: string; // TODO: move up
  options?: Partial<SelectOptionUi>[] | Observable<Partial<SelectOptionUi>[]>;
  externalOptions?: {
    fetchCodelist: (
      query: string,
      page: number,
    ) => Observable<PagedSearchResult>;
    deduplicate: (
      options: SelectOption[],
      externalOptions: SelectOption[],
    ) => SelectOption[];
    threshold?: number;
  };
  view?: "chip" | "list";
  restCall?: (query: string) => Observable<any[]>;
  labelField?: string;
  selectLabelField?: string | ((item) => string);
  hint?: string;
  asAutocomplete?: boolean;
  asSimpleValues?: boolean;
  convert?: (value) => any;
  isSuffixUnsupported?: boolean;
}

export interface RepeatChipOptions extends Options {
  useDialog?: boolean;
  options?: any[] | Observable<any[]>;
  codelistId?: string;
  restCall?: (http: HttpClient, query: string) => Observable<any[]>;
  labelField?: string;
}

export interface SelectOptions extends Options {
  options?: Partial<SelectOptionUi>[] | Observable<Partial<SelectOptionUi>[]>;
  codelistId?: string;
  fieldLabel?: string;
  externalLabel?: string;
  showSearch?: boolean;
  allowNoValue?: boolean;
  noValueLabel?: string;
  change?: any;
  hooks?: any;
  resetOnHide?: boolean;
  multiple?: boolean;
  simple?: boolean;
  useFirstValueInitially?: boolean;
  hintStart?: string;
}

export interface TableOptions extends Options, TableProps {}

export interface CheckboxOptions extends Options {
  fieldLabel?: string;
  click?: ((field: FormlyFieldConfig, event?: any) => void) | any;
}

export interface RadioboxOptions extends Options {
  fieldLabel?: string;
  options?: any[] | Observable<any[]>;
  click?: ((field: FormlyFieldConfig, event?: any) => void) | any;
}

export interface InputOptions extends Options {
  type?: "number" | "password";
  fieldLabel?: string;
  disabled?: boolean;
  contextHelpId?: string;
  validators?: any;
  validation?: any;
  suffix?: any;
  prefix?: any;
  min?: number;
  max?: number;
  maxLength?: number;
  animation?: boolean;
  hintStart?: string | any;
  updateOn?: "change" | "blur" | "submit";
  keydown?: (field: FormlyFieldConfig, event) => void;
  placeholder?: string;
}

export interface TextAreaOptions extends Options {
  fieldLabel?: string;
  rows?: number;
  autosize?: boolean;
  autosizeMinRows?: number;
  autosizeMaxRows?: number;
  updateOn?: "change" | "blur" | "submit";
}
// TODO: use AutocompleteProps instead
export interface AutocompleteOptions extends Options {
  fieldLabel?: string;
  placeholder?: string;
  highlightMatches?: boolean;
  hideDeleteButton?: boolean;
  options?: any[] | Observable<any[]>;
  codelistId?: string;
  dynamicCodelistId?: Signal<string>;
}

export interface UnitInputOptions extends InputOptions {
  unitOptions?: SelectOptionUi[] | Observable<SelectOptionUi[]>;
  codelistId?: string;
  fieldGroup?: any;
}

export interface SpatialOptions {
  expressions?: any;
  defaultValue?: any;
  required?: boolean;
  limitTypes?: SpatialLocationType[];
  max?: number;
}

export class FormFieldHelper {
  protected transloco = inject(TranslocoService);
  documentTreeStore = inject(DocumentTreeStore);
  treeStoreLongTermFileStorage = inject(LongTermFileStorageTreeStore);
  config = inject(ConfigService);

  // remember view components for print view
  protected viewComponents: { [field: string]: Component } = {};

  addSection(label: string, fields: any[], options?: any) {
    return {
      wrappers: ["section"],
      className: options?.optional ? "optional" : undefined,
      props: {
        label: label,
      },
      fieldGroup: fields,
    };
  }

  addSubSection(id: string, label: string, fields: any[], options?: any) {
    const value = {
      key: id,
      wrappers: ["sub-section"],
      props: {},
      expressions: {
        hide: options?.hideExpression,
      },
      fieldGroup: fields,
      ...options,
    };
    value.props.label = label;
    return value;
  }

  addGroup(id: string, label: string, fields: any[], options?) {
    const expressions = this.initExpressions(options?.expressions);
    return <FormlyFieldConfig>{
      key: id,
      id: options?.id,
      className: options?.className,
      fieldGroupClassName: options?.fieldGroupClassName ?? "flex-row",
      wrappers: options?.wrappers ?? ["panel"],
      props: {
        externalLabel: label,
        contextHelpId: options?.contextHelpId,
        required: options?.required,
      },
      fieldGroup: fields,
      expressions: {
        ...expressions,
        hide: options?.hideExpression,
      },
      validators: options?.validators,
    };
  }

  addGroupSimple(id: string, fields: any[], options?: any) {
    return this.addGroup(id, null, fields, {
      fieldGroupClassName: options?.fieldGroupClassName ?? "",
      wrappers: [],
      ...options,
    });
  }

  /**
   * Add a text area with the id `elementIdPrefix + id`
   * @param id
   * @param label
   * @param elementIdPrefix is needed here to remember text area height correctly
   * @param options
   */
  addTextArea(
    id: string,
    label: string,
    elementIdPrefix: string = "",
    options?: TextAreaOptions,
  ): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return <FormlyFieldConfig>{
      key: id,
      type: "textarea",
      className: options?.className ?? "flex-1",
      id: elementIdPrefix + id,
      wrappers: options?.wrappers ?? ["panel", "form-field"],
      resetOnHide: options?.resetOnHide,
      props: {
        externalLabel: label,
        label: options?.fieldLabel,
        autosize: options?.autosize ?? false,
        rows: options?.rows ?? "3",
        autosizeMinRows: options?.autosizeMinRows,
        autosizeMaxRows: options?.autosizeMaxRows,
        attributes: {},
        appearance: "outline",
        required: options?.required,
        hasInlineContextHelp: options?.hasInlineContextHelp,
        contextHelpId: options?.contextHelpId,
        description: options?.hintStart,
      },
      modelOptions: {
        updateOn: options?.updateOn ?? "blur",
      },
      expressions: {
        ...expressions,
        "props.attributes.aria-labelledby": (field: FormlyFieldConfig) =>
          getAriaLabelByField(field),
      },
    };
  }

  addTextAreaInline(
    id: string,
    label: string,
    elementIdPrefix: string,
    options: TextAreaOptions = {},
  ): FormlyFieldConfig {
    return this.addTextArea(id, null, elementIdPrefix, {
      className: "top-align-suffix flex-1",
      wrappers: options?.wrappers ?? ["form-field"],
      fieldLabel: label,
      ...options,
    });
  }

  addAddressCard(id, label, options?) {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "address-card",
      wrappers: ["panel"],
      expressions: expressions,
      props: {
        externalLabel: label,
        required: options?.required,
        allowedTypes: options?.allowedTypes,
        allowedTypesByAddressType: options?.allowedTypesByAddressType,
        disabledCondition: options?.disabledCondition,
        max: options?.max,
      },
      validators: {
        ...options?.validators,
      },
    };
  }

  addDocumentCard(key: string, options?) {
    return <FormlyFieldConfig>{
      key: key,
      type: "documentReferenceSelector",
      className: "flex-1",
      props: {
        treeStore: this.documentTreeStore,
        ...options,
      },
      expressions: options.expressions,
      hooks: options.hooks,
    };
  }

  addLongTermFileStorageCard(key: string, options?) {
    return <FormlyFieldConfig>{
      key: key,
      type: "documentReferenceSelector",
      className: "flex-1",
      props: {
        treeStore: this.treeStoreLongTermFileStorage,
        ...options,
      },
      expressions: options.expressions,
      hooks: options.hooks,
    };
  }

  /**
   * @deprecated use addRepeatList
   */
  addRepeatChip(id, label, options?: RepeatChipOptions) {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      id: options?.id,
      type: "repeatChip",
      wrappers: ["panel"],
      defaultValue: [],
      expressions: expressions,
      props: {
        externalLabel: label,
        required: options?.required,
        useDialog: options?.useDialog,
        options: options?.options,
        codelistId: options?.codelistId,
        restCall: options?.restCall,
        labelField: options?.labelField,
      },
    };
  }

  addRepeatList(id, label, options?: RepeatListOptions) {
    const expressions = this.initExpressions(options?.expressions);
    let placeholder = this.determinePlaceholder(options);

    return <FormlyFieldConfig>{
      key: id,
      type: "repeatList",
      wrappers: options?.wrappers ?? ["panel"],
      className: options?.className,
      defaultValue: options?.defaultValue ?? [],
      fieldGroupClassName: options?.fieldGroupClassName,
      props: {
        externalLabel: label,
        placeholder: placeholder,
        fieldLabel: options?.fieldLabel,
        options: options?.options,
        codelistId: options?.codelistId,
        required: options?.required,
        asSelect: options?.asSelect,
        showSearch: options?.showSearch,
        hasInlineContextHelp: options?.hasInlineContextHelp,
        contextHelpId: options?.contextHelpId,
        isSuffixUnsupported: options?.isSuffixUnsupported,
        change: options?.change,
        remove: options?.remove,
        view: options?.view,
        hint: options?.hint,
        restCall: options?.restCall,
        labelField: options?.labelField,
        selectLabelField: options?.selectLabelField ?? options?.labelField,
        asAutocomplete: options?.asAutocomplete ?? false,
        asSimpleValues: options?.asSimpleValues,
        convert: options?.convert,
      },
      expressions: expressions,
      validators: options?.validators,
    };
  }

  addExtendedRepeatList(id, label, options: RepeatListOptions) {
    let repeatList = this.addRepeatList(id, label, {
      ...options,
      asAutocomplete: true,
      labelField: "value",
    });
    (repeatList.props as RepeatListProps).externalOptions = {
      ...options.externalOptions,
    };
    return repeatList;
  }

  addRepeatDetailList(
    id,
    label,
    options?: RepeatDetailListOptions,
  ): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    this.viewComponents[id] = options?.viewComponent;
    return {
      key: id,
      type: "repeatDetailList",
      wrappers: options?.wrappers ?? ["panel"],
      className: options?.className,
      props: {
        externalLabel: label,
        required: options?.required,
        titleField: options?.titleField,
        fields: options?.fields,
        _types: options?._types,
        viewComponent: options?.viewComponent,
      },
      expressions: expressions,
      validators: options?.validators,
    };
  }

  addExplanationText(
    id,
    label,
    options?: ExplanationTextOptions,
  ): FormlyFieldConfig {
    return {
      key: id,
      type: "explanationText",
      props: {
        label: label,
        explanation: options?.explanation,
        buttonLink: options?.buttonLink,
      },
    };
  }

  addButtonToggles(
    id: string,
    label: string,
    options?: ButtonTogglesOptions,
  ): FormlyFieldConfig {
    return {
      key: id,
      type: "button-toggles",
      wrappers: ["panel"],
      defaultValue: options?.defaultValue,
      props: {
        label: label,
        externalLabel: label,
        options: options?.options,
        contextHelpId: options?.contextHelpId,
        hideLabel: options?.hideLabel,
      },
    };
  }

  addRepeatDistributionDetailList(
    id,
    label,
    options?: RepeatDetailListOptions,
  ): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "repeatDistributionDetailList",
      wrappers: options?.wrappers ?? ["panel"],
      className: options?.className,
      props: {
        externalLabel: label,
        required: options?.required,
        // TODO: put those options in an options-object since they are used in nested components
        supportUpload: options?.supportUpload ?? true,
        supportLink: options?.supportLink ?? true,
        enableFileUploadOverride: options?.enableFileUploadOverride,
        enableFileUploadReuse: options?.enableFileUploadReuse,
        enableFileUploadRename: options?.enableFileUploadRename,
        jsonTemplate: options?.jsonTemplate,
        backendUrl: options.backendUrl,
        infoText: options?.infoText,
        fields: options?.fields[0].fieldGroup,
      },
      expressions: expressions,
      validators: options?.validators,
    };
  }

  private determinePlaceholder(options: RepeatListOptions) {
    let placeholder = options?.placeholder;
    if (!placeholder && options?.asSelect)
      placeholder = this.transloco.translate("form.placeholder.choose");
    if (!placeholder && options?.codelistId)
      placeholder = this.transloco.translate("form.placeholder.chooseOrEnter");
    if (!placeholder)
      placeholder = this.transloco.translate("form.placeholder.enter");
    return placeholder;
  }

  addRepeatListInline(id, label, options: RepeatListOptions = {}) {
    if (options.className) options.className = `${options.className} ${id}`;
    return this.addRepeatList(id, null, {
      fieldLabel: label,
      wrappers: [],
      className: "flex-1",
      ...options,
    });
  }

  addRepeat(id, label, options?: RepeatOptions): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "repeat",
      wrappers: options?.wrappers ?? ["panel"],
      className: options?.className,
      defaultValue: options?.required ? (options?.defaultValue ?? [{}]) : null,
      props: {
        externalLabel: label,
        required: options?.required,
        minLength: options?.required ? 1 : undefined,
        maxLength: options?.maxLength,
        menuOptions: options?.menuOptions,
        hasInlineContextHelp: options?.hasInlineContextHelp,
        contextHelpId: options?.contextHelpId,
        hasExtendedGap: options?.hasExtendedGap,
        showBorder: options?.showBorder,
        addButtonTitle: options?.addButtonTitle,
        noDrag: options?.noDrag,
        attributes: { "data-cy": `repeat-${id}` },
        canRemove: options?.canRemove,
      },
      fieldArray: {
        fieldGroupClassName: options?.fieldGroupClassName ?? "flex-row",
        fieldGroup: options?.fields,
      },
      expressions: expressions,
      validators: options?.validators,
    };
  }

  addAutocomplete(id, label, options?: AutocompleteOptions): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "autocomplete",
      className: options?.className,
      wrappers: options?.wrappers ?? ["panel", "form-field"],
      expressions: expressions,
      defaultValue: options?.defaultValue ?? undefined,
      props: {
        externalLabel: label,
        label: options?.fieldLabel,
        placeholder:
          options?.placeholder ??
          this.transloco.translate("form.placeholder.chooseOrEnter"),
        appearance: "outline",
        required: options?.required,
        highlightMatches: options?.highlightMatches,
        hideDeleteButton: options?.hideDeleteButton,
        options: options?.options,
        codelistId: options?.codelistId,
        dynamicCodelistId: options?.dynamicCodelistId,
        hasInlineContextHelp: options?.hasInlineContextHelp,
        contextHelpId: options?.contextHelpId,
      },
    };
  }

  addAutoCompleteInline(id, label, options: AutocompleteOptions = {}) {
    return this.addAutocomplete(id, null, {
      fieldLabel: label,
      wrappers: ["form-field"],
      className: "flex-1",
      ...options,
    });
  }

  addInput(id, label, options?: InputOptions): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      id: options?.id,
      type: "input",
      className: options?.className ?? "flex-1",
      wrappers: options?.wrappers ?? ["form-field"],
      defaultValue: options?.defaultValue,
      props: {
        type: options?.type,
        externalLabel: label,
        label: options?.fieldLabel,
        required: options?.required,
        hasInlineContextHelp: options?.hasInlineContextHelp,
        appearance: "outline",
        disabled: options?.disabled,
        contextHelpId: options?.contextHelpId,
        addonRight: options?.suffix,
        addonLeft: options?.prefix,
        buttonConfig: options?.buttonConfig,
        min: options?.min,
        max: options?.max,
        maxLength: options?.maxLength,
        hintStart: options?.hintStart,
        keydown: options?.keydown,
        animation: options?.animation,
        placeholder: options?.placeholder,
        hideInPreview: options?.hideInPreview ?? false,
        attributes: { "data-cy": `input-${id}` },
      },
      modelOptions: {
        updateOn: options?.updateOn ?? "blur",
      },
      expressions: {
        ...expressions,
        "props.attributes.aria-labelledby": (field: FormlyFieldConfig) =>
          getAriaLabelByField(field),
      },
      validation: options?.validation,
      validators: options?.validators,
      asyncValidators: options?.asyncValidators,
      hooks: options?.hooks,
    };
  }

  addInputInline(id, label, options: InputOptions = {}): FormlyFieldConfig {
    return this.addInput(id, null, {
      fieldLabel: label,
      wrappers: options?.wrappers ?? ["form-field"],
      ...options,
    });
  }

  addUnitInput(id, label, options?: UnitInputOptions): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return <FormlyFieldConfig>{
      key: id,
      id: options?.id,
      type: "unit-input",
      className: options?.className,
      wrappers: options?.wrappers ?? ["panel", "form-field"],
      props: {
        type: options?.type,
        externalLabel: label,
        label: options?.fieldLabel,
        required: options?.required,
        hasInlineContextHelp: options?.hasInlineContextHelp,
        appearance: "outline",
        disabled: options?.disabled,
        contextHelpId: options?.contextHelpId,
        addonRight: options?.suffix,
        addonLeft: options?.prefix,
        buttonConfig: options?.buttonConfig,
        min: options?.min,
        max: options?.max,
        maxLength: options?.maxLength,
        hintStart: options?.hintStart,
        keydown: options?.keydown,
        animation: options?.animation,
        placeholder: options?.placeholder,
        hideInPreview: options?.hideInPreview ?? false,
        // [attributes] must be defined first for assigning values, e.g. aria-labelledby below.
        attributes: {},
        unitOptions: options?.unitOptions,
        codelistId: options?.codelistId,
      },
      modelOptions: {
        updateOn: options?.updateOn ?? "change",
      },
      expressions: {
        ...expressions,
        "props.attributes.aria-labelledby": (field: FormlyFieldConfig) =>
          getAriaLabelByField(field),
      },
      validation: options?.validation,
      validators: options?.validators,
      asyncValidators: options?.asyncValidators,
      hooks: options?.hooks,
      fieldGroup: options?.fieldGroup,
    };
  }

  addUnitInputInline(
    id,
    label,
    options: UnitInputOptions = {},
  ): FormlyFieldConfig {
    return this.addUnitInput(id, null, {
      fieldLabel: label,
      wrappers: options?.wrappers ?? ["form-field"],
      ...options,
    });
  }

  addSelect(id, label, options?: SelectOptions): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "ige-select",
      className: options?.className,
      defaultValue: options?.defaultValue ?? null,
      wrappers:
        options?.wrappers === undefined
          ? ["panel", "form-field"]
          : options?.wrappers,
      props: {
        placeholder:
          options?.placeholder ??
          this.transloco.translate("form.placeholder.choose"),
        label: options?.fieldLabel,
        hintStart: options?.hintStart,
        externalLabel: options?.externalLabel === null ? undefined : label,
        appearance: "outline",
        required: options?.required,
        options: options?.options,
        showSearch: options?.showSearch,
        allowNoValue: options?.allowNoValue ?? !options?.required,
        noValueLabel: options?.noValueLabel,
        codelistId: options?.codelistId,
        hasInlineContextHelp: options?.hasInlineContextHelp,
        change: options?.change,
        contextHelpId: options?.contextHelpId,
        multiple: options?.multiple,
        simple: options?.simple,
        useFirstValueInitially: options?.useFirstValueInitially,
      },
      validators: options?.validators,
      expressions: expressions,
      hooks: options?.hooks,
      resetOnHide: options?.resetOnHide,
    };
  }

  addSelectInline(id, label, options: SelectOptions = {}) {
    return this.addSelect(id, null, {
      fieldLabel: label,
      wrappers: ["form-field"],
      className: options.className ?? "flex-1",
      ...options,
    });
  }

  addTable(id, label, options?: TableOptions): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "table",
      className: options?.className,
      wrappers: options?.wrappers,
      props: {
        externalLabel: label,
        required: options?.required,
        columns: options?.columns,
        batchValidUntil: options?.batchValidUntil,
        supportUpload: options?.supportUpload ?? true,
        dialog: options?.dialog,
        batchActions: options?.batchActions ?? [],
        allowDuplicate: options?.allowDuplicate,
        customAddFn: options?.customAddFn,
        duplicatePostfixField: options?.duplicatePostfixField,
      },
      validators: options?.validators,
      expressions: expressions,
    };
  }

  addPreviewImage(id, label, options?): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "previewImage",
      wrappers: options?.wrappers ?? ["panel"],
      expressions: expressions,
      props: {
        additionalSelectors: options?.additionalSelectors,
        disableUpload: options?.disableUpload,
        required: options?.required,
        externalLabel: label,
      },
    };
  }

  addSpatial(id, label, options?: SpatialOptions) {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "leaflet",
      wrappers: [],
      expressions: expressions,
      defaultValue: options?.defaultValue,
      props: {
        required: options?.required,
        mapOptions: {},
        externalLabel: label,
        height: 386,
        limitTypes: options?.limitTypes,
        max: options?.max,
      },
    };
  }

  addDatepicker(id, label, options?: DatePickerOptions) {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "datepicker",
      className: options?.className ?? "ige-date-picker width-date-small",
      wrappers:
        options?.wrappers === undefined
          ? ["panel", "form-field"]
          : options?.wrappers,
      defaultValue: null,
      props: {
        label: options?.fieldLabel,
        externalLabel: label,
        placeholder: options?.placeholder ?? "TT.MM.JJJJ",
        appearance: "outline",
        required: options?.required,
        datepickerOptions: options?.datepickerOptions,
        addonRight: options?.suffix,
        addonLeft: options?.prefix,
        hasInlineContextHelp: options?.hasInlineContextHelp,
        contextHelpId: options?.contextHelpId,
        hintStart: options?.hintStart,
      },
      expressions: expressions,
      validators: options?.validators,
    };
  }

  addDatepickerInline(id, label, options: any = {}) {
    return this.addDatepicker(id, null, {
      fieldLabel: label,
      wrappers: options?.wrappers ?? ["form-field"],
      ...options,
    });
  }

  addTimepicker(id, label, options: any = {}) {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "timepicker",
      className: options?.className ?? "width-date-small",
      wrappers:
        options?.wrappers === undefined
          ? ["panel", "form-field"]
          : options?.wrappers,
      defaultValue: null,
      props: {
        label: options?.fieldLabel,
        externalLabel: label,
        placeholder: options?.placeholder,
        appearance: "outline",
        required: options?.required,
        hasInlineContextHelp: options?.hasInlineContextHelp,
        contextHelpId: options?.contextHelpId,
      },
      expressions: expressions,
      validators: options?.validators,
    };
  }

  addTimepickerInline(id, label, options: Options = {}) {
    return this.addTimepicker(id, null, {
      fieldLabel: label,
      wrappers: options?.wrappers ?? ["form-field"],
      ...options,
    });
  }

  addDateRange(id, label, options?): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "date-range",
      className:
        options?.className === undefined
          ? "ige-date-picker"
          : options?.className,
      wrappers:
        options?.wrappers === undefined ? ["form-field"] : options?.wrappers,
      // defaultValue: null,
      /*fieldGroup: [
        { type: "input", key: "start" },
        { type: "input", key: "end" },
      ],*/
      props: {
        label: options?.fieldLabel,
        placeholder: "Zeitraum eingeben ...",
        externalLabel: label,
        appearance: "outline",
        required: options?.required,
      },
      expressions: expressions,
      validators: options?.validators ?? {
        required: {
          expression: (ctrl) =>
            !options?.required ||
            !(ctrl.value?.start === null && ctrl.value?.end === null),
        },
      },
    };
  }

  addCheckbox(id, label, options?: CheckboxOptions): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "checkbox",
      className: options?.className,
      wrappers: options?.wrappers ?? ["panel"],
      defaultValue: options?.defaultValue ?? false,
      props: {
        externalLabel: label,
        label: options?.fieldLabel,
        indeterminate: false,
        click: options?.click,
        isSuffixUnsupported: true,
        hasInlineContextHelp: options?.hasInlineContextHelp,
      },
      expressions: expressions,
    };
  }

  addToggle(id, label, options?: CheckboxOptions): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "toggle",
      className: options?.className,
      wrappers: options?.wrappers ?? ["panel"],
      defaultValue: options?.defaultValue ?? false,
      props: {
        color: "accent",
        externalLabel: label,
        label: options?.fieldLabel,
      },
      expressions: expressions,
    };
  }

  addCheckboxInline(id, label, options: CheckboxOptions = {}) {
    return this.addCheckbox(id, null, {
      fieldLabel: label,
      wrappers: ["inline-help"],
      ...options,
    });
  }

  addRadioboxes(id, label, options?: RadioboxOptions): FormlyFieldConfig {
    const expressions = this.initExpressions(options?.expressions);
    return {
      key: id,
      type: "radio",
      wrappers: options?.wrappers ?? ["panel", "form-field", "inline-help"],
      className: options?.className ?? "ige-radios",
      defaultValue: options?.defaultValue ?? null,
      props: {
        appearance: "outline",
        label: options?.fieldLabel,
        externalLabel: label,
        labelProp: "value",
        valueProp: "id",
        options: options?.options,
        required: options?.required,
        click: options?.click,
      },
      expressions: expressions,
    };
  }

  addIncomingReferences(
    label = "Zugeordnete Datensätze",
    showOnStart?: boolean,
    showToggleButton?: boolean,
    messageNoReferences?: string,
    referencesHint?: string,
    options?,
  ): FormlyFieldConfig {
    return {
      type: "referencedDocuments",
      wrappers: ["panel"],
      className: options?.className,
      props: {
        externalLabel: label,
        showOnStart: showOnStart,
        showToggleButton: showToggleButton,
        messageNoReferences: messageNoReferences,
        referencesHint: referencesHint,
        hasInlineContextHelp: options?.hasInlineContextHelp,
        contextHelpId: options?.contextHelpId,
        queryOptions: options?.queryOptions,
      },
    };
  }

  addCategorizedSelect(
    id: string,
    label: string,
    options: CategorizedSelectProps,
  ) {
    return {
      key: id,
      id: id,
      type: "categorized-select",
      wrappers: ["panel"],
      defaultValue: options?.defaultValue ?? [],
      className: options?.className,
      expressions: options?.expressions,
      props: {
        codelistId: options?.codelistId,
        externalLabel: label,
        placeholder: this.determinePlaceholder({ asSelect: true }),
        disabled: options?.disabled,
        required: options?.required,
        showHeader: options?.showHeader,
        categories: options?.categories,
        contextHelpId: options?.contextHelpId,
        restrictToSingleCategory: options?.restrictToSingleCategory,
      },
    };
  }

  findFieldElementWithIdPath(
    fieldConfig: FormlyFieldConfig[],
    id: string,
  ): FieldConfigPosition {
    if (!fieldConfig) return null;
    let currentFieldConfigPosition = null;
    id.split(".").forEach((idPart) => {
      currentFieldConfigPosition = FormFieldHelper.findFieldElementWithId(
        currentFieldConfigPosition?.fieldConfig ?? fieldConfig,
        idPart,
      );
    });
    return currentFieldConfigPosition;
  }

  static findFieldElementWithId(
    fieldConfig: FormlyFieldConfig[],
    id: string,
    parentId?: string,
  ): FieldConfigPosition {
    if (!fieldConfig) return null;

    // Use a queue for breadth-first search
    const queue: Array<{ parent: any; config: FormlyFieldConfig[] }> = [
      { parent: null, config: fieldConfig },
    ];

    while (queue.length > 0) {
      const item = queue.shift();

      if (!item) continue;

      // Check all fields at current level first
      const meetsParentCondition = parentId ? item.parent === parentId : true;
      if (meetsParentCondition) {
        const index = item.config.findIndex((field) => field.key === id);
        if (index !== -1) {
          return { fieldConfig: item.config, index, field: item.config[index] };
        }
      }

      // Add all child fieldGroups to queue for next level processing
      item.config.forEach((item) => {
        if (item.fieldGroup) {
          queue.push({ parent: item.key, config: item.fieldGroup });
        }
      });
    }

    return null;
  }

  // TODO: merge with findFieldElementWithId
  findParentFieldElementWithId(
    fieldConfig: FormlyFieldConfig[],
    id: string,
    fieldConfigParent: FormlyFieldConfig[] = null,
    parentIndex: number = null,
  ): FieldConfigPosition {
    if (!fieldConfig) return null;

    const index = fieldConfig.findIndex((field) => {
      if (field.key === id) return true;
    });

    if (index !== -1)
      return {
        fieldConfig: fieldConfigParent,
        index: parentIndex,
        field: fieldConfig[index],
      };

    let subFound = null;
    fieldConfig.some((item, index) => {
      subFound = this.findParentFieldElementWithId(
        item.fieldGroup,
        id,
        fieldConfig,
        index,
      );
      return subFound;
    });
    return subFound;
  }

  static addBefore(info: FieldConfigPosition, field: FormlyFieldConfig) {
    info.fieldConfig.splice(info.index, 0, field);
  }

  static addAfter(info: FieldConfigPosition, field: FormlyFieldConfig) {
    info.fieldConfig.splice(info.index + 1, 0, field);
  }

  findSectionWithLabel(fieldConfig: FormlyFieldConfig[], label: string) {
    if (!fieldConfig) return null;
    let result = null;

    fieldConfig.some((item) => {
      // if section is in a group go one level down
      if (!item.wrappers?.includes("section")) {
        result = this.findSectionWithLabel(item.fieldGroup, label);
      } else if (item.props?.label === label) {
        result = item;
      }
      return result !== null;
    });
    return result;
  }

  addAfter(info: FieldConfigPosition, ...field: FormlyFieldConfig[]) {
    info.fieldConfig.splice(info.index + 1, 0, ...field);
  }

  addBefore(info: FieldConfigPosition, ...field: FormlyFieldConfig[]) {
    info.fieldConfig.splice(info.index, 0, ...field);
  }

  /**
   * Updates or adds validators to a field with the given ID.
   *
   * @param id - The ID of the field to update.
   * @param validators - An object containing the validators to add or update.
   * @param fieldConfig - The configuration array of form fields.
   */
  updateValidators(
    id: string,
    validators: {
      [key: string]: { expression: any; message: string } | string[];
    },
    fieldConfig: FormlyFieldConfig[],
  ) {
    const fieldPosition = FormFieldHelper.findFieldElementWithId(
      fieldConfig,
      id,
    );
    const targetField = fieldPosition.fieldConfig[fieldPosition.index];
    targetField.validators = {
      ...(targetField.validators ?? {}),
      ...validators,
    };
  }

  private initExpressions(expressions = {}) {
    return {
      "props.disabled": (field: FormlyFieldConfig) =>
        field?.options?.formState?.disabled ?? false,
      ...expressions,
    };
  }
}
