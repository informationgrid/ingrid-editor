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
import { ChangeDetectionStrategy, Component, model } from "@angular/core";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { FormControl, ReactiveFormsModule } from "@angular/forms";
import { MatButton, MatIconButton } from "@angular/material/button";
import { MatError, MatFormField, MatHint } from "@angular/material/form-field";
import { MatIcon } from "@angular/material/icon";
import { MatInput } from "@angular/material/input";
import { TranslocoDirective, TranslocoPipe } from "@jsverse/transloco";

/**
 * Returns the normalized URL or null if it's not a valid http(s) URL.
 *
 * The existing UrlValidator is not used, since it rejects valid URLs, like
 * those with long top-level domains, umlauts or a query without a path.
 */
/** The backend only loads this number of links. */
export const MAX_LINKS = 10;

export function normalizeUrl(value: string): string | null {
  // the parser itself also accepts whitespaces and missing slashes
  if (!/^https?:\/\/[^\s/]\S*$/i.test(value)) return null;
  return URL.canParse(value) ? new URL(value).href : null;
}

@Component({
  selector: "ige-link-list",
  templateUrl: "./link-list.component.html",
  styleUrl: "./link-list.component.scss",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    MatButton,
    MatError,
    MatFormField,
    MatHint,
    MatIcon,
    MatIconButton,
    MatInput,
    TranslocoDirective,
    TranslocoPipe,
  ],
})
export class LinkListComponent {
  readonly links = model.required<string[]>();

  /** True if the input contains a link, which has not been added yet. */
  readonly hasPendingInput = model(false);

  readonly maxLinks = MAX_LINKS;

  readonly control = new FormControl("", { nonNullable: true });

  constructor() {
    this.control.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((value) => this.hasPendingInput.set(value.trim() !== ""));
  }

  add() {
    const link = this.control.value.trim();
    if (!link) return;

    const url = normalizeUrl(link);
    if (this.links().length >= MAX_LINKS) {
      this.showError("max");
    } else if (url === null) {
      this.showError("url");
    } else if (this.links().some((item) => normalizeUrl(item) === url)) {
      this.showError("duplicate");
    } else {
      this.links.update((links) => [...links, link]);
      this.control.reset();
    }
  }

  remove(link: string) {
    this.links.update((links) => links.filter((item) => item !== link));
  }

  // the error is removed automatically with the next change of the input
  private showError(error: "url" | "duplicate" | "max") {
    this.control.setErrors({ [error]: true });
    this.control.markAsTouched();
  }
}
