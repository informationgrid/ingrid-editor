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
  Component,
  DoCheck,
  DestroyRef,
  ChangeDetectorRef,
  inject,
  OnInit,
  ChangeDetectionStrategy,
} from "@angular/core";
import {
  FieldArrayType,
  FieldGroupTypeConfig,
  FieldTypeConfig,
  FormlyField,
  FormlyFieldConfig,
  FormlyFieldProps,
  FormlyValidationMessage,
} from "@ngx-formly/core";
import { FormArray } from "@angular/forms";
import {
  CdkDrag,
  CdkDragDrop,
  CdkDragHandle,
  CdkDropList,
  moveItemInArray,
} from "@angular/cdk/drag-drop";
import { clone } from "../../../shared/utils";
import { FormErrorComponent } from "../../../+form/form-shared/ige-form-error/form-error.component";
import { MatIcon } from "@angular/material/icon";
import { MatTooltip } from "@angular/material/tooltip";
import { MatIconButton } from "@angular/material/button";
import { AddButtonComponent } from "../../../shared/add-button/add-button.component";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";

export interface RepeatProps extends FormlyFieldProps {
  menuOptions: {
    key: string;
    value: any;
    fields: FormlyFieldConfig<FieldGroupTypeConfig>;
  }[];
  noDrag: boolean;
  ariaLabel: string;
  hasExtendedGap: boolean;
  showBorder: boolean;
  addButtonTitle: string;
  canRemove: (id: number) => boolean;
}

interface GroupedField {
  key: string;
  entries: { field: FormlyFieldConfig; index: number }[];
}

const builtTypes = new WeakMap<FormlyFieldConfig, string | undefined>();

@Component({
  selector: "ige-repeat",
  templateUrl: "./repeat.component.html",
  styleUrls: ["./repeat.component.scss"],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [
    FormErrorComponent,
    CdkDropList,
    CdkDrag,
    MatIcon,
    CdkDragHandle,
    MatTooltip,
    MatIconButton,
    AddButtonComponent,
    FormlyValidationMessage,
    FormlyField,
  ],
})
export class RepeatComponent
  extends FieldArrayType<FieldTypeConfig<RepeatProps>>
  implements OnInit, DoCheck
{
  private destroyRef = inject(DestroyRef);
  private cdr = inject(ChangeDetectorRef);

  canBeDragged = false;

  groupedFields: GroupedField[] = [];
  private groupedEntries: {
    field: FormlyFieldConfig;
    type: string;
  }[] = [];
  menuSections: any;

  ngOnInit(): void {
    this.menuSections =
      this.field.props.menuOptions?.reduce((res, cur) => {
        res[cur.key] = cur.value;
        return res;
      }, {}) ?? null;

    this.createGroupedFields();
    this.updateDragState();

    this.formControl.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.cdr.markForCheck());
  }

  ngDoCheck(): void {
    this.createGroupedFields();
    this.updateDragState();
  }

  drop(event: CdkDragDrop<FormlyFieldConfig>) {
    moveItemInArray(
      this.field.fieldGroup,
      event.previousIndex,
      event.currentIndex,
    );
    moveItemInArray(this.model, event.previousIndex, event.currentIndex);

    for (let i = 0; i < this.field.fieldGroup.length; i++) {
      this.field.fieldGroup[i].key = `${i}`;
    }
    this.options.build(this.field);
    this.createGroupedFields();
  }

  onPopulate(field: FieldTypeConfig<RepeatProps>) {
    if (!field.props.menuOptions) {
      super.onPopulate(field);
      return;
    }

    field.fieldGroup = field.fieldGroup ?? [];
    const firstChangedEntry = field.fieldGroup.findIndex(
      (entry, index) => builtTypes.get(entry) !== field.model?.[index]?._type,
    );

    if (firstChangedEntry !== -1) {
      const formArray = field.formControl as unknown as FormArray | undefined;
      for (let i = field.fieldGroup.length - 1; i >= firstChangedEntry; i--) {
        const entry = field.fieldGroup[i];
        field.fieldGroup.splice(i, 1);
        const controlIndex =
          formArray?.controls.indexOf(entry.formControl) ?? -1;
        if (formArray && controlIndex !== -1) {
          const control = formArray.at(controlIndex);
          formArray.removeAt(controlIndex, { emitEvent: false });
          control.setParent(null);
        }
      }
    }

    const initialLength = field.fieldGroup.length;
    super.onPopulate(field);

    const length = field.model ? field.model.length : 0;

    for (let i = initialLength; i < length; i++) {
      const type = field.model[i]?._type;
      const fields = this.getFieldsFromModelType(field, type);
      field.fieldGroup[i] = { ...clone(fields), key: `${i}` };
      builtTypes.set(field.fieldGroup[i], type);
    }
  }

  private getFieldsFromModelType(
    field: FieldTypeConfig<RepeatProps>,
    type: string,
  ) {
    return field.props.menuOptions.find((opt) => opt.key === type)?.fields;
  }

  addItem(type?: string) {
    if (this.field.props.menuOptions) {
      this.add(null, { _type: type });
    } else {
      this.add();
    }
  }

  private updateDragState() {
    this.canBeDragged =
      this.formControl.enabled &&
      !this.field.props.menuOptions &&
      !this.props.noDrag &&
      this.formControl.value?.length > 1;
  }

  private createGroupedFields() {
    const entries = (this.field.fieldGroup ?? []).map((field, index) => ({
      field,
      type: this.model?.[index]?._type ?? "none",
    }));
    if (
      entries.length === this.groupedEntries.length &&
      entries.every(
        (entry, index) =>
          entry.field === this.groupedEntries[index].field &&
          entry.type === this.groupedEntries[index].type,
      )
    ) {
      return;
    }

    this.groupedEntries = entries;
    const groups = new Map<string, GroupedField>();
    entries.forEach(({ field, type }, index) => {
      let group = groups.get(type);
      if (!group) {
        group = { key: type, entries: [] };
        groups.set(type, group);
      }
      group.entries.push({ field, index });
    });
    this.groupedFields = [...groups.values()];
  }

  protected removeItem(index: number) {
    if (!this.props.canRemove || this.props.canRemove(this.model[index])) {
      this.remove(index);
    }
  }
}
