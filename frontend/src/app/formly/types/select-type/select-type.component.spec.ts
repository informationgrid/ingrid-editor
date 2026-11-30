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
import { createHostFactory, SpectatorHost } from "@ngneat/spectator/vitest";
import { FormGroup, ReactiveFormsModule } from "@angular/forms";
import { provideZonelessChangeDetection } from "@angular/core";
import { FormlyForm, provideFormlyCore } from "@ngx-formly/core";
import { MatSelectModule } from "@angular/material/select";
import { SelectTypeComponent } from "./select-type.component";

describe("SelectTypeComponent", () => {
  let spectator: SpectatorHost<FormlyForm>;
  let form: FormGroup;

  const createHost = createHostFactory({
    component: FormlyForm,
    imports: [ReactiveFormsModule, MatSelectModule],
    providers: [
      provideZonelessChangeDetection(),
      provideFormlyCore([
        {
          types: [{ name: "ige-select", component: SelectTypeComponent }],
        },
      ]),
    ],
  });

  it("keeps the first option when initialized without a value", () => {
    form = new FormGroup({});
    spectator = createHost(
      `<formly-form [fields]="fields" [form]="form" [model]="model"></formly-form>`,
      {
        hostProps: {
          fields: [
            {
              key: "selection",
              type: "ige-select",
              props: {
                options: [{ label: "First option", value: "first" }],
                simple: true,
                useFirstValueInitially: true,
              },
            },
          ],
          form,
          model: {},
        },
      },
    );

    spectator.detectChanges();

    expect(form.value.selection).toBe("first");
  });
});
