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
  signal,
  ViewChild,
} from "@angular/core";
import { UploadCheckService } from "./upload-check.service";
import { AsyncPipe, DatePipe } from "@angular/common";
import {
  MatCell,
  MatCellDef,
  MatColumnDef,
  MatHeaderCell,
  MatHeaderCellDef,
  MatHeaderRow,
  MatHeaderRowDef,
  MatRow,
  MatRowDef,
  MatTable,
  MatTableDataSource,
} from "@angular/material/table";
import { MatSort, MatSortHeader } from "@angular/material/sort";
import { MatPaginator } from "@angular/material/paginator";
import { MatCheckbox } from "@angular/material/checkbox";
import { MatButton } from "@angular/material/button";
import { MatDivider } from "@angular/material/divider";
import { MatIcon } from "@angular/material/icon";
import { MatTooltip } from "@angular/material/tooltip";
import { Router } from "@angular/router";
import { merge, Observable } from "rxjs";
import { map, shareReplay, tap } from "rxjs/operators";
import { ConfigService } from "../../../../app/services/config/config.service";
import { RxStompService } from "../../../../app/rx-stomp.service";
import { PageTemplateComponent } from "../../../../app/shared/page-template/page-template.component";
import { JobHandlerHeaderComponent } from "../../../../app/shared/job-handler-header/job-handler-header.component";
import { ResultTableHeaderComponent } from "../../../../app/+research/result-table/result-table-header/result-table-header.component";

interface UploadCheckReport {
  catalogId: string;
  url: string;
  valid: boolean;
  uuid: string;
  state: string;
}

interface UploadCheckLog {
  isRunning?: boolean;
  progress?: number;
  startTime?: Date | string;
  endTime?: Date | string;
  errors?: string[];
  report?: UploadCheckReport[];
}

@Component({
  selector: "ige-upload-check",
  templateUrl: "./upload-check.component.html",
  styleUrls: ["./upload-check.component.scss"],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [
    PageTemplateComponent,
    JobHandlerHeaderComponent,
    ResultTableHeaderComponent,
    MatButton,
    MatCheckbox,
    MatDivider,
    MatTable,
    MatSort,
    MatColumnDef,
    MatHeaderCellDef,
    MatHeaderCell,
    MatCellDef,
    MatCell,
    MatSortHeader,
    MatIcon,
    MatTooltip,
    MatHeaderRowDef,
    MatHeaderRow,
    MatRowDef,
    MatRow,
    MatPaginator,
    AsyncPipe,
    DatePipe,
  ],
})
export class UploadCheckComponent {
  @ViewChild(MatSort, { static: false })
  set sort(value: MatSort) {
    if (this.dataSource) {
      this.dataSource.sort = value;
    }
  }

  @ViewChild(MatPaginator, { static: false })
  set paginator(value: MatPaginator) {
    if (this.dataSource) {
      this.dataSource.paginator = value;
    }
  }

  private result: UploadCheckReport[] = [];
  dataSource = new MatTableDataSource<UploadCheckReport>([]);
  displayedColumns = ["status", "file", "dataset", "state"];
  onlyShowErrors = true;
  isRunning = signal(false);
  progress = signal(0);
  endTime = signal<Date | string | null>(null);
  checkedUploads = signal(0);
  missingUploads = signal(0);
  errors = signal<string[]>([]);
  showMore = signal(false);

  liveLog: Observable<UploadCheckLog> = merge(
    this.uploadCheck.getJobInfo().pipe(
      map((value) => ({
        ...value?.info,
        isRunning: value?.isRunning ?? false,
      })),
    ),
    this.rxStompService
      .watch(`/topic/jobs/uvp-upload-check/${ConfigService.catalogId}`)
      .pipe(map((msg) => JSON.parse(msg.body))),
  ).pipe(
    tap((data) => this.handleReport(data)),
    shareReplay({ bufferSize: 1, refCount: true }),
  );

  constructor(
    private router: Router,
    private uploadCheck: UploadCheckService,
    private rxStompService: RxStompService,
  ) {}

  start() {
    this.isRunning.set(true);
    this.progress.set(0);
    this.endTime.set(null);
    this.checkedUploads.set(0);
    this.missingUploads.set(0);
    this.errors.set([]);
    this.result = [];
    this.dataSource.data = [];
    this.uploadCheck.start().subscribe();
  }

  stop() {
    this.uploadCheck.stop().subscribe(() => this.isRunning.set(false));
  }

  private handleReport(data: UploadCheckLog) {
    if (!data) return;

    const running = data.isRunning ?? !data.endTime;
    this.isRunning.set(running);
    this.progress.set(data.progress ?? (data.endTime ? 100 : 0));

    if (running) {
      this.endTime.set(null);
      this.errors.set([]);
      this.result = [];
      this.checkedUploads.set(0);
      this.missingUploads.set(0);
      this.filter(this.onlyShowErrors);
      return;
    }

    this.endTime.set(data.endTime ?? null);
    this.errors.set(data.errors ?? []);
    if (Array.isArray(data.report)) {
      this.result = data.report;
      this.checkedUploads.set(data.report.length);
      this.missingUploads.set(data.report.filter((item) => !item.valid).length);
      this.filter(this.onlyShowErrors);
    }
  }

  filter(onlyErrors: boolean) {
    this.onlyShowErrors = onlyErrors;
    this.dataSource.data = onlyErrors
      ? this.result.filter((item) => !item.valid)
      : [...this.result];
  }

  fileName(url: string) {
    const path = url.split(/[?#]/, 1)[0];
    return path.split("/").filter(Boolean).pop() ?? url;
  }

  stateLabel(state: string) {
    return state === "published" ? "Veröffentlicht" : "Entwurf";
  }

  openDataset(uuid: string) {
    if (!uuid) return;
    this.router.navigate([`${ConfigService.catalogId}/form`, { id: uuid }]);
  }
}
