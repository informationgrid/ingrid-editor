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
import { signal } from "@angular/core";
import { FormControl } from "@angular/forms";
import { AddressTypeComponent } from "./address-type.component";

describe("AddressTypeComponent", () => {
  it("marks drag reordering dirty and updates both address lists", () => {
    const firstRef = { ref: "first" };
    const secondRef = { ref: "second" };
    const originalRefs = [firstRef, secondRef];
    const firstAddress = { id: "first" };
    const secondAddress = { id: "second" };
    const formControl = new FormControl(originalRefs);
    const component = Object.create(
      AddressTypeComponent.prototype,
    ) as AddressTypeComponent;
    Object.defineProperty(component, "formControl", { value: formControl });
    Object.defineProperty(component, "resolvedAddresses", {
      value: signal([firstAddress, secondAddress]),
    });

    component.drop({ previousIndex: 0, currentIndex: 1 } as any);

    expect(formControl.value).toEqual([secondRef, firstRef]);
    expect(formControl.dirty).toBe(true);
    expect(originalRefs).toEqual([firstRef, secondRef]);
    expect(component.resolvedAddresses()).toEqual([
      secondAddress,
      firstAddress,
    ]);
  });
});
