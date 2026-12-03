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
  AfterContentInit,
  computed,
  DestroyRef,
  Directive,
  inject,
  signal,
} from "@angular/core";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { MatStepper } from "@angular/material/stepper";
import { startWith } from "rxjs/operators";

/**
 * Allows to move forward only one step at a time by calling `next()`, while
 * every previous step can be opened directly.
 *
 * A linear stepper alone is not sufficient: steps stay completed when going
 * back, so that the steps in between could be skipped afterwards. Therefore,
 * only the steps before the selected one are marked as completed.
 */
@Directive({
  selector: "mat-stepper[igeStepByStep]",
  exportAs: "igeStepByStep",
})
export class StepByStepDirective implements AfterContentInit {
  private stepper = inject(MatStepper, { self: true });
  private destroyRef = inject(DestroyRef);

  readonly selectedIndex = signal(0);
  readonly isFirst = computed(() => this.selectedIndex() === 0);
  readonly isLast = signal(false);

  constructor() {
    this.stepper.linear = true;
  }

  ngAfterContentInit() {
    this.stepper.steps.changes
      .pipe(startWith(null), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.updateState(this.stepper.selectedIndex));

    this.stepper.selectionChange
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((event) => this.updateState(event.selectedIndex));
  }

  next() {
    if (this.isLast()) return;

    this.stepper.selected.completed = true;
    this.stepper.next();
  }

  previous() {
    this.stepper.previous();
  }

  /** Opens a previous step, which can also be one before the directly previous step. */
  select(index: number) {
    if (index < this.selectedIndex()) this.stepper.selectedIndex = index;
  }

  private updateState(selectedIndex: number) {
    this.stepper.steps.forEach(
      (step, index) => (step.completed = index < selectedIndex),
    );
    this.selectedIndex.set(selectedIndex);
    this.isLast.set(selectedIndex === this.stepper.steps.length - 1);
  }
}
