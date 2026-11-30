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
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  ElementRef,
  inject,
  OnDestroy,
  signal,
  viewChild,
} from "@angular/core";
import { FieldType } from "@ngx-formly/material";
import { GeoJSON, Map, MapOptions, Polyline } from "leaflet";
import { MatDialog } from "@angular/material/dialog";
import { SpatialDialogComponent } from "./spatial-dialog/spatial-dialog.component";
import { LeafletService } from "./leaflet.service";
import {
  SpatialListComponent,
  SpatialLocation,
  SpatialLocationWithColor,
} from "./spatial-list/spatial-list.component";
import {
  catchError,
  debounceTime,
  distinctUntilChanged,
  filter,
  map,
  startWith,
  switchMap,
  take,
  tap,
} from "rxjs/operators";
import { Observable, of } from "rxjs";
import { ContextHelpService } from "../../../services/context-help/context-help.service";
import { FieldTypeConfig } from "@ngx-formly/core";
import { TranslocoDirective, TranslocoService } from "@jsverse/transloco";
import { MatButton, MatFabButton } from "@angular/material/button";
import { MatTooltip } from "@angular/material/tooltip";
import { NgClass } from "@angular/common";
import { MatIcon } from "@angular/material/icon";
import { FormErrorComponent } from "../../../+form/form-shared/ige-form-error/form-error.component";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { BwastrLocatorService } from "./spatial-dialog/bwastr-spatial/bwastr-locator.service";
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from "../../../dialogs/confirm/confirm-dialog.component";

@Component({
  selector: "ige-formly-leaflet-type",
  templateUrl: "leaflet-type.component.html",
  styleUrls: ["leaflet-type.component.scss"],
  imports: [
    MatFabButton,
    MatTooltip,
    NgClass,
    MatIcon,
    MatButton,
    FormErrorComponent,
    SpatialListComponent,
    TranslocoDirective,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LeafletTypeComponent
  extends FieldType<FieldTypeConfig>
  implements AfterViewInit, OnDestroy
{
  private dialog = inject(MatDialog);
  private contextHelpService = inject(ContextHelpService);
  private leafletService = inject(LeafletService);
  private translocoService = inject(TranslocoService);
  private destroyRef = inject(DestroyRef);
  private bwastrLocatorService = inject(BwastrLocatorService);

  readonly leaflet = viewChild<ElementRef>("leaflet");

  locationsWithColor = signal<SpatialLocationWithColor[]>([]);
  hasAnyLocations = computed<boolean>(
    () => this.locationsWithColor().length > 0,
  );
  maxLocationsReached = computed<boolean>(
    () => this.locationsWithColor().length >= this.props.max,
  );
  mapHasMoved = signal<boolean>(false);
  private leafletReference: L.Map;
  private drawnSpatialRefs: (Polyline<any> | GeoJSON)[] = [];

  private applyMapInteractivity() {
    if (!this.leafletReference) return;
    const isDisabled = this.formControl?.disabled;
    const zoomContainer: HTMLElement | undefined = (
      this.leafletReference as any
    ).zoomControl?.getContainer?.();

    if (isDisabled) {
      this.leafletReference.dragging.disable();
      this.leafletReference.doubleClickZoom.disable();
      if (zoomContainer) zoomContainer.style.display = "none";
    } else {
      // Show zoom buttons again when enabled
      if (zoomContainer) zoomContainer.style.display = "";
      // Only enable interactions if something is drawn/shown on the map
      if (this.drawnSpatialRefs.length > 0) {
        this.leafletReference.dragging.enable();
        this.leafletReference.doubleClickZoom.enable();
      }
    }
  }

  ngAfterViewInit() {
    this.leaflet().nativeElement.style.height = this.props.height + "px";
    this.leaflet().nativeElement.style.width = "100%";

    try {
      const options: MapOptions = this.props.mapOptions;
      this.leafletReference = this.leafletService.initMap(
        this.leaflet().nativeElement,
        { ...options, scrollWheelZoom: false },
      );

      // when switching from a folder to a document with leaflet map then we need
      // to call resize event to prevent incorrect map display
      // @ts-ignore
      (<Map>this.leafletReference)._onResize();
      this.leafletReference.on("dragend", () => this.mapHasMoved.set(true));

      // Keep map interactivity in sync with control enabled/disabled state
      this.formControl.statusChanges
        .pipe(
          startWith(this.formControl.status),
          takeUntilDestroyed(this.destroyRef),
        )
        .subscribe(() => this.applyMapInteractivity());

      this.formControl.valueChanges
        .pipe(
          startWith(this.formControl.value),
          debounceTime(0),
          distinctUntilChanged(),
          switchMap((value) => this.updateBoundingBoxObservable(value || [])),
          takeUntilDestroyed(this.destroyRef),
        )
        .subscribe();
    } catch (e: any) {
      console.error("Problem initializing the map component.", e);
      this.updateLocations([]);
      this.formControl.setValue([]);
      throw Error("Problem initializing the map component: " + e.message);
    }
  }

  private updateLocations(locations: SpatialLocationWithColor[]) {
    this.locationsWithColor.set(locations);
  }

  private updateBoundingBoxObservable(
    locations: SpatialLocation[],
  ): Observable<any> {
    if (!this.leafletReference) return of([]);

    this.updateLocations([]);
    this.leafletService.removeDrawnBoundingBoxes(
      this.leafletReference,
      this.drawnSpatialRefs,
    );
    this.drawnSpatialRefs = [];

    const hasCoordinates = locations.some((location) =>
      this.leafletService.containsCoordinates(location),
    );

    // we need to call fitBounds in order to fully initialize map (see #7508)
    this.leafletService.zoomToInitialBox(this.leafletReference);

    const coloredLocations =
      this.leafletService.extendLocationsWithColor(locations);
    this.updateLocations(coloredLocations);

    if (locations.length === 0 || !hasCoordinates) {
      this.leafletReference.dragging.disable();
      this.leafletReference.doubleClickZoom.disable();
      return of([]);
    }

    return this.leafletService
      .drawSpatialRefs(this.leafletReference, coloredLocations)
      .pipe(
        tap((spatialRefs) => {
          this.drawnSpatialRefs = spatialRefs;
          // Enable interactions only if the form control is enabled
          if (!this.formControl.disabled) {
            this.leafletReference.dragging.enable();
            this.leafletReference.doubleClickZoom.enable();
          }
        }),
        catchError((e) => {
          console.warn("Failed to update bounding box.", e);
          return of([]);
        }),
      );
  }

  /**
   * Destroy the map to handle the view cache functionality of ng2.After the first init the leaflet is already initialised.
   * See also:
   * https://github.com/angular/angular/issues/4478
   * https://github.com/angular/angular/issues/1618
   */
  public ngOnDestroy(): void {
    try {
      if (this.leafletReference) {
        if (this.leafletReference.remove) {
          this.leafletReference.clearAllEventListeners();
          this.leafletReference.remove();
        }
        this.leafletReference = null;
      }
      const leaflet = this.leaflet();
      if (leaflet && leaflet.nativeElement.remove) {
        leaflet.nativeElement.remove();
      }
    } catch (e) {
      console.warn(
        "Failed to update bounding box during destroy. Map already unloaded?",
        e,
      );
    }
  }

  openSpatialDialog(locationIndex?: number) {
    const locations = this.formControl.value ?? [];
    this.dialog
      .open(SpatialDialogComponent, {
        width: "90%",
        disableClose: true,
        maxWidth: 1260,
        minWidth: "min(600px, 100%)",
        data: {
          location: locations[locationIndex],
          limitTypes: this.props.limitTypes,
        },
        ariaLabel: "Raumbezug hinzufügen",
      })
      .afterClosed()
      .subscribe((result: SpatialLocation) => {
        if (result) {
          // Insert or update the selected location
          if (locationIndex >= 0) {
            locations[locationIndex] = result;
          } else {
            locations.push(result);
          }

          // Update form control immediately with the selected location
          this.formControl.setValue([...locations]);
          this.formControl.markAsDirty();

          // add additional bounding box for bwastr if chosen by user
          if (result.type === "bwastr") {
            this.dialog
              .open(ConfirmDialogComponent, {
                data: <ConfirmDialogData>{
                  title: `Bounding-Box hinzufügen?`,
                  message: `Möchten Sie die Bounding-Box der BWasStr.-Strecke zusätzlich als Raumbezug hinzufügen?
                  Bei „Nein“ wird in der Portalansicht ggf. kein Raumbezug angezeigt (z. B. bei Seewasserstraßen).`,
                  buttons: [
                    { text: "Nein" },
                    {
                      text: "Ja",
                      alignRight: true,
                      id: "confirm",
                      emphasize: true,
                    },
                  ],
                },
              })
              .afterClosed()
              .pipe(filter((result) => result))
              .subscribe(() =>
                this.addBBoxForBwaStr(
                  result,
                  locationIndex ?? locations.length - 1,
                ),
              );
          }
        }
      });
  }

  removeLocation(index: number) {
    this.formControl.value.splice(index, 1);
    this.formControl.setValue([...this.formControl.value]);
    this.formControl.markAsDirty();
  }

  highlightLocation(index: number) {
    const locations: SpatialLocationWithColor[] = this.formControl.value;
    if (index !== null) {
      if (!this.leafletService.containsCoordinates(locations[index])) return;

      const bounds = this.leafletService.getBoundingBoxFromLayers([
        this.drawnSpatialRefs[index],
      ]);
      if (bounds) this.leafletReference.fitBounds(bounds);
    } else {
      const bounds = this.leafletService.getBoundingBoxFromLayers(
        this.drawnSpatialRefs,
      );
      if (bounds) {
        this.leafletReference.fitBounds(bounds, { maxZoom: 18 });
      } else {
        this.leafletService.zoomToInitialBox(this.leafletReference);
      }
    }

    this.mapHasMoved.set(locations.length === 1 ? false : index != null);
  }

  showContextHelp() {
    this.contextHelpService.showContextHelpPopup(
      "Raumbezug",
      of(this.translocoService.translate("spatial.generalHelp")),
    );
  }

  addBBoxForBwaStr(location: SpatialLocation, neighborIndex: number) {
    this.bwastrLocatorService
      .getSectionBoundingBox(location.bwastr)
      .pipe(
        take(1),
        catchError(() => of(undefined)),
        map((response) =>
          response
            ? ({
                type: "free",
                title: location.title,
                value: {
                  lat1: response.lat1,
                  lon1: response.lon1,
                  lat2: response.lat2,
                  lon2: response.lon2,
                },
              } as SpatialLocation)
            : undefined,
        ),
        map((additionalBBox) => {
          if (!additionalBBox) return;
          const current = this.formControl.value ?? [];
          current.splice(neighborIndex + 1, 0, additionalBBox);

          this.formControl.setValue([...current]);
          this.formControl.markAsDirty();
        }),
      )
      .subscribe();
  }
}
