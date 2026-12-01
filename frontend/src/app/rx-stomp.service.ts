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
import { Injectable } from "@angular/core";
import { IWatchParams, RxStomp } from "@stomp/rx-stomp";
import { IMessage, StompHeaders } from "@stomp/stompjs";
import { defer, Observable } from "rxjs";
import { finalize } from "rxjs/operators";

@Injectable({
  providedIn: "root",
})
export class RxStompService extends RxStomp {
  private activeWatchCount = 0;
  private disconnectTimeout?: ReturnType<typeof setTimeout>;
  private readonly disconnectGracePeriod = 10000;

  constructor() {
    super();
  }

  override watch(
    destination: string,
    headers?: StompHeaders,
  ): Observable<IMessage>;
  override watch(options: IWatchParams): Observable<IMessage>;
  override watch(
    destination: string | IWatchParams,
    headers?: StompHeaders,
  ): Observable<IMessage> {
    return defer(() => {
      this.acquireWatch();
      const messages =
        typeof destination === "string"
          ? super.watch(destination, headers)
          : super.watch(destination);
      return messages.pipe(finalize(() => this.releaseWatch()));
    });
  }

  private acquireWatch() {
    if (this.disconnectTimeout) {
      clearTimeout(this.disconnectTimeout);
      this.disconnectTimeout = undefined;
    }

    if (this.activeWatchCount === 0 && !this.active) {
      this.activate();
    }
    this.activeWatchCount++;
  }

  private releaseWatch() {
    this.activeWatchCount--;
    if (this.activeWatchCount === 0) {
      this.disconnectTimeout = setTimeout(() => {
        if (this.activeWatchCount === 0) {
          this.deactivate();
        }
      }, this.disconnectGracePeriod);
    }
  }
}
