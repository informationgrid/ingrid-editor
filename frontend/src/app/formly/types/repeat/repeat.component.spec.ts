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
import {
  FormlyFieldConfig,
  FormlyForm,
  provideFormlyCore,
} from "@ngx-formly/core";
import { withFormlyMaterial } from "@ngx-formly/material";
import { FormsModule, FormGroup, ReactiveFormsModule } from "@angular/forms";
import { provideZonelessChangeDetection } from "@angular/core";
import { MatIconTestingModule } from "@angular/material/icon/testing";
import { MatFormFieldModule } from "@angular/material/form-field";
import { MatInputModule } from "@angular/material/input";
import { MatSnackBarModule } from "@angular/material/snack-bar";
import { getTranslocoModule } from "../../../transloco-testing.module";
import { RepeatComponent } from "./repeat.component";

describe("RepeatComponent", () => {
  let spectator: SpectatorHost<FormlyForm>;
  let form: FormGroup;
  let fields: FormlyFieldConfig[];

  const createHost = createHostFactory({
    component: FormlyForm,
    imports: [
      FormsModule,
      ReactiveFormsModule,
      MatFormFieldModule,
      MatInputModule,
      MatIconTestingModule,
      MatSnackBarModule,
      getTranslocoModule(),
    ],
    providers: [
      provideZonelessChangeDetection(),
      provideFormlyCore([
        {
          types: [{ name: "repeat", component: RepeatComponent }],
        },
        ...withFormlyMaterial(),
      ]),
    ],
  });

  function render(model: any, hidden = false) {
    form = new FormGroup({});
    fields = [
      {
        key: "items",
        type: "repeat",
        hide: hidden,
        defaultValue: [],
        props: {
          menuOptions: [
            {
              key: "a",
              value: "Type A",
              fields: {
                fieldGroup: [
                  {
                    key: "alphaOnly",
                    type: "input",
                    props: { label: "Alpha only" },
                  },
                ],
              },
            },
            {
              key: "b",
              value: "Type B",
              fields: {
                fieldGroup: [
                  {
                    key: "betaOnly",
                    type: "input",
                    props: { label: "Beta only" },
                  },
                ],
              },
            },
          ],
        },
      },
    ];
    spectator = createHost(
      `<formly-form [fields]="config" [form]="form" [model]="model"></formly-form>`,
      { hostProps: { config: fields, form, model } },
    );
  }

  it("renders rows grouped by their menu option type", () => {
    render({
      items: [
        { _type: "a", alphaOnly: "A" },
        { _type: "b", betaOnly: "B" },
        { _type: "a", alphaOnly: "A2" },
      ],
    });

    expect(spectator.queryAll("ige-repeat .flex-row")).toHaveLength(3);
    expect(
      spectator
        .queryAll(".section-title")
        .map((title) => title.textContent.trim()),
    ).toEqual(["Type A", "Type B"]);
  });

  it("rebuilds rows when resetModel changes their type and array length", () => {
    render({ items: [{ _type: "a", alphaOnly: "old" }] });

    spectator.component.options.resetModel({
      items: [
        { _type: "b", betaOnly: "new" },
        { _type: "b", betaOnly: "newer" },
      ],
    });
    spectator.detectChanges();

    expect(spectator.queryAll("ige-repeat .flex-row")).toHaveLength(2);
    const labels = spectator
      .queryAll("mat-label")
      .map((label) => label.textContent.trim());
    expect(labels).toEqual(["Beta only", "Beta only"]);
    expect(form.value.items).toEqual([
      { betaOnly: "new" },
      { betaOnly: "newer" },
    ]);

    spectator.component.options.resetModel({
      items: [{ _type: "b", betaOnly: "one" }],
    });
    spectator.detectChanges();

    expect(spectator.queryAll("ige-repeat .flex-row")).toHaveLength(1);
  });

  it("rebuilds hidden entries without a rendered repeat component", () => {
    render({ items: [{ _type: "a", alphaOnly: "old" }] }, true);

    spectator.component.options.resetModel({
      items: [{ _type: "b", betaOnly: "new" }],
    });
    spectator.detectChanges();

    expect(fields[0].fieldGroup[0].fieldGroup[0].key).toBe("betaOnly");
  });
});
