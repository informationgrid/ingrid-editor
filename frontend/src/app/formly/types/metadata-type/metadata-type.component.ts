/*
 * ==================================================
 * Copyright (C) 2024-2026 wemove digital solutions GmbH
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
  Component,
  DestroyRef,
  inject,
  OnDestroy,
  OnInit,
  signal,
  ChangeDetectionStrategy,
} from "@angular/core";
import { FieldType } from "@ngx-formly/material";
import {
  FieldTypeConfig,
  FormlyFieldConfig,
  FormlyFieldProps,
} from "@ngx-formly/core";
import { FormLabelComponent } from "../../wrapper/form-label/form-label.component";
import { AsyncPipe, NgTemplateOutlet } from "@angular/common";
import { MatChipListbox, MatChipOption } from "@angular/material/chips";
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
} from "@angular/forms";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { debounceTime, distinctUntilChanged, startWith } from "rxjs/operators";
import { FormErrorComponent } from "../../../+form/form-shared/ige-form-error/form-error.component";
import { TranslocoDirective } from "@jsverse/transloco";
import { MetadataTypeShortComponent } from "./metadata-type-short/metadata-type-short.component";
import { MatButton, MatIconButton } from "@angular/material/button";
import { MatIcon } from "@angular/material/icon";
import { Observable } from "rxjs";
import { ContextHelpService } from "../../../services/context-help/context-help.service";
import { FormStateService } from "../../../+form/form-state.service";
import { ConfigService } from "../../../services/config/config.service";
import { removeNullOrEmptyFields } from "../../../shared/utils";

export interface MetadataProps extends FormlyFieldProps {
  availableOptions: MetadataOption[];
  disabledOptions: { [key: string]: boolean };
  externalLabel: string;
  hasContextHelp: boolean;
}

export interface MetadataOption {
  label: string;
  required?: boolean;
  typeOptions: MetadataOptionItems[];
  contextHelpKey?: string;
  hide?: boolean;
}

export interface MetadataOptionItems {
  key?: string;
  multiple: boolean;
  hidden?: boolean;
  hide?: (field: FormlyFieldConfig) => boolean;
  items?: MetadataOptionItem[];
  codelistId?: string; // only needed for preview
  asyncItems?: Observable<MetadataOptionItem[]>;
  onChange?: (field: FormlyFieldConfig, value: any) => void;
}

export interface MetadataOptionItem {
  key?: string;
  label: string;
  completeLabel?: string;
  value: any;
  contextHelpKey?: string;
  hide?: boolean;
  onClick?: (field: FormlyFieldConfig, previousValue: any) => void;
}

@Component({
  selector: "ige-metadata-type",
  imports: [
    FormLabelComponent,
    MatChipListbox,
    MatChipOption,
    ReactiveFormsModule,
    FormErrorComponent,
    TranslocoDirective,
    MetadataTypeShortComponent,
    MatButton,
    MatIcon,
    AsyncPipe,
    MatIconButton,
    NgTemplateOutlet,
  ],
  templateUrl: "./metadata-type.component.html",
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: "./metadata-type.component.scss",
})
export class MetadataTypeComponent
  extends FieldType<FieldTypeConfig<MetadataProps>>
  implements OnInit, OnDestroy
{
  private contextHelpService = inject(ContextHelpService);
  private formStateService = inject(FormStateService);
  private configService = inject(ConfigService);
  private destroyRef = inject(DestroyRef);

  aForm: FormGroup = null;
  private cleanForm: any;

  displayedOptions = signal<MetadataOption[]>([]);
  private previousValue: any;
  private metadataValidator: ValidatorFn;
  showShort: boolean = true;
  hasOptionsSelected: boolean;

  compareChips(chip1: any, chip2: any): boolean {
    return chip1 && chip2
      ? chip1.key !== undefined
        ? chip1.key === chip2.key
        : chip1 === chip2
      : chip1 === chip2;
  }

  ngOnInit(): void {
    this.displayedOptions.set(
      this.props.availableOptions.filter((option) => !option.hide),
    );
    this.initForm();
    this.formControl.valueChanges
      .pipe(
        startWith(this.formControl.value),
        debounceTime(10),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((value) => {
        const data = value ?? {};
        this.aForm.patchValue({ ...this.cleanForm, ...data }, {});
        this.displayedOptions.set([
          ...this.props.availableOptions.filter((option) => !option.hide),
        ]);
        // show short version only when at least one option was chosen
        if (!this.hasValue(data)) this.showShort = false;
        this.hasOptionsSelected = this.hasValue(data);
      });
    this.aForm.valueChanges
      .pipe(
        distinctUntilChanged((a, b) => JSON.stringify(a) === JSON.stringify(b)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((data) => {
        this.previousValue = this.formControl.value;
        this.formControl.setValue(data);
        this.props?.change?.(this.field, this.previousValue);
      });

    this.metadataValidator = (
      _control: AbstractControl,
    ): ValidationErrors | null =>
      this.aForm.invalid ? { required: true } : null;
    this.formControl.addValidators(this.metadataValidator);
  }

  ngOnDestroy() {
    super.ngOnDestroy();
    if (this.formControl && this.metadataValidator) {
      this.formControl.removeValidators(this.metadataValidator);
      this.formControl.updateValueAndValidity({ emitEvent: false });
    }
  }

  private hasValue(data: any) {
    return Object.values(data).some((value) => value);
  }

  showInlineContextHelp(event: MouseEvent, key: string, label: string) {
    event.stopImmediatePropagation();
    this.showContextHelp(event.target as HTMLElement, key, label);
  }

  showContextHelp(event: HTMLElement, key: string, label: string) {
    this.contextHelpService.showContextHelp(
      this.configService.$userInfo.value.currentCatalog.type,
      this.formStateService.metadata().docType,
      key,
      label,
      event,
    );
  }

  private initForm() {
    const formDef = {};
    const optionsTop = this.props.availableOptions;

    optionsTop.forEach((topOption) => {
      const typeOptions = topOption.typeOptions;
      typeOptions.forEach((option) => {
        if (option.key !== undefined) {
          formDef[option.key] = new FormControl(undefined);
        } else {
          option.items.forEach((item) => {
            formDef[item.key] = new FormControl(undefined);
          });
        }
      });
    });

    this.aForm = new FormGroup(formDef);
    const initialValue = this.aForm.getRawValue();
    removeNullOrEmptyFields(initialValue);
    this.formControl.setValue({ ...initialValue, ...this.formControl.value });
    this.cleanForm = initialValue;
  }

  handleOptionClick(item: MetadataOptionItem) {
    this.formControl.markAsDirty();
    item.onClick?.(this.field, this.previousValue);
  }
}
