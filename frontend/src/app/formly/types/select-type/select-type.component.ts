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
  DestroyRef,
  inject,
  OnInit,
  signal,
} from "@angular/core";
import { FieldType } from "@ngx-formly/material/form-field";
import { MatSelect, MatSelectChange } from "@angular/material/select";
import { FormControl, ReactiveFormsModule } from "@angular/forms";
import {
  MatOption,
  MatPseudoCheckbox,
  MatPseudoCheckboxState,
} from "@angular/material/core";
import { debounceTime, filter, map, tap } from "rxjs/operators";
import { BehaviorSubject, combineLatest, Observable, of } from "rxjs";
import {
  FieldTypeConfig,
  FormlyAttributes,
  FormlyFieldProps,
} from "@ngx-formly/core";
import { BackendOption } from "../../../store/codelist/codelist.model";
import { NgxMatSelectSearchModule } from "ngx-mat-select-search";
import { NgTemplateOutlet } from "@angular/common";
import { MatDivider } from "@angular/material/divider";
import { AriaLabelPipe } from "../../../directives/aria-label.pipe";
import { SelectOptionUi } from "../../../services/codelist/codelist.service";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";

interface SelectTypeProps extends FormlyFieldProps {
  options?: Partial<SelectOptionUi>[] | Observable<Partial<SelectOptionUi>[]>;
  codelistId?: string;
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
  selectAllOption?: boolean;
  compareWith?: any;
  disableOptionCentering?: boolean;
}

@Component({
  selector: "ige-select-type",
  templateUrl: "./select-type.component.html",
  styleUrls: ["./select-type.component.scss"],
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatOption,
    MatPseudoCheckbox,
    MatSelect,
    ReactiveFormsModule,
    NgxMatSelectSearchModule,
    NgTemplateOutlet,
    MatDivider,
    AriaLabelPipe,
    FormlyAttributes,
  ],
})
export class SelectTypeComponent
  extends FieldType<FieldTypeConfig<SelectTypeProps>>
  implements OnInit
{
  private destroyRef = inject(DestroyRef);

  public filterCtrl = new FormControl();

  defaultOptions = {
    props: {
      options: [],
    },
  };

  selectOptions = signal<BackendOption[]>(null);
  filteredOptions = signal<BackendOption[]>([]);
  private selectAllValue!: { options: any; value: any[] };
  private optionsLoaded$ = new BehaviorSubject<boolean>(false);

  ngOnInit() {
    if (!this.props.simple && !this.props.compareWith) {
      this.props.compareWith = (o1: any, o2: any) => {
        return o1?.key === o2?.key;
      };
    } else if (this.props.simple) {
      this.props.compareWith = (o1: any, o2: any) => {
        return o1 === o2 || o1?.key === o2;
      };
    }

    this.filterCtrl.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((value) => this.filteredOptions.set(this.search(value)));

    combineLatest([this.formControl.valueChanges, this.optionsLoaded$])
      .pipe(
        debounceTime(0),
        filter(([, ready]) => ready),
        tap(([value]) => this.updateSelectField(value)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe();

    let options = this.props.options as Observable<any[]>;
    if (!(options instanceof Observable)) {
      options = of(options);
    }
    options
      .pipe(
        filter((data) => data !== undefined && data.length > 0),
        // take(1),
        map((options) =>
          options.map(
            (option) =>
              <BackendOption>{ key: option.value, value: option.label },
          ),
        ),
        tap((data) => this.selectOptions.set(data)),
        tap((data) => this.filteredOptions.set(data)),
        tap(() => this.optionsLoaded$.next(true)),
        tap(() => {
          let value = this.formControl.value;
          if (!value && this.props.useFirstValueInitially) {
            this.formControl.setValue(this.filteredOptions()[0].key);
            value = this.formControl.value;
          }
          this.updateSelectField(value);
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe();
  }

  private updateSelectField(value: any) {
    if (value === undefined) {
      // if value is undefined, set formControl to null
      this.formControl.setValue(null, { emitEvent: false });
    } else if (!this.props.simple) {
      if (value && value?._codelistId === undefined) {
        this.formControl.setValue({
          key: value.key ?? null,
          value: value.value,
          _codelistId: this.props.codelistId ?? null,
        });
      }
      if (value?.key === null && !value?.value) {
        this.formControl.setValue(null);
      }
    } else if (this.props.multiple) {
      // if simple and multiple, value is an array. set as array
      let simpleValues = value?.map((item) => item?.key ?? item) ?? null;
      this.formControl.setValue(simpleValues, { emitEvent: false });
    } else if (value?.key) {
      // if simple and not multiple, value is an object. set as string
      this.formControl.setValue(value.key);
    }
  }

  getSelectAllState(options: any[]): MatPseudoCheckboxState {
    if (this.empty || this.value.length === 0) {
      return "unchecked";
    }

    return this.value.length !== this.getSelectAllValue(options).length
      ? "indeterminate"
      : "checked";
  }

  toggleSelectAll(options: any[]) {
    const selectAllValue = this.getSelectAllValue(options);
    this.formControl.setValue(
      !this.value || this.value.length !== selectAllValue.length
        ? selectAllValue
        : [],
    );

    this.formControl.markAsDirty();
  }

  change($event: MatSelectChange) {
    if (this.props.change) {
      this.props.change(this.field, $event);
    }
  }

  _getAriaLabelledby(): string {
    if (this.props.attributes && this.props.attributes["aria-labelledby"]) {
      return this.props.attributes["aria-labelledby"] + "";
    }

    if (this.formField && this.formField._labelId) {
      return this.formField._labelId;
    }

    return undefined;
  }

  private getSelectAllValue(options: any[]) {
    if (!this.selectAllValue || options !== this.selectAllValue.options) {
      const flatOptions: any[] = [];
      options.forEach((o) =>
        o.group ? flatOptions.push(...o.group) : flatOptions.push(o),
      );

      this.selectAllValue = {
        options,
        value: flatOptions.filter((o) => !o.disabled).map((o) => o.value),
      };
    }

    return this.selectAllValue.value;
  }

  search(value: string) {
    let filter = value.toLowerCase();
    return this.selectOptions().filter(
      (option) => option.value.toLowerCase().indexOf(filter) !== -1,
    );
  }

  itemId(item: BackendOption) {
    return item.key ?? item;
  }
}
