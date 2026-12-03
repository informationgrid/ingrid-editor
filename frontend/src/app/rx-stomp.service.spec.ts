/*
 * ==================================================
 * Copyright (C) 2026 wemove digital solutions GmbH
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
import { RxStomp } from "@stomp/rx-stomp";
import { NEVER } from "rxjs";
import { RxStompService } from "./rx-stomp.service";

describe("RxStompService", () => {
  let service: RxStompService;
  let active: boolean;

  beforeEach(() => {
    vi.useFakeTimers();
    service = new RxStompService();
    active = false;
    vi.spyOn(service, "active", "get").mockImplementation(() => active);
    vi.spyOn(service, "activate").mockImplementation(() => {
      active = true;
    });
    vi.spyOn(service, "deactivate").mockImplementation(async () => {
      active = false;
    });
    vi.spyOn(RxStomp.prototype, "watch").mockReturnValue(NEVER);
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it("does not connect until a watch observable is subscribed", () => {
    const activate = vi.spyOn(service, "activate");
    const messages = service.watch("/topic/test");

    expect(activate).not.toHaveBeenCalled();
    const subscription = messages.subscribe();
    expect(activate).toHaveBeenCalledOnce();
    subscription.unsubscribe();
  });

  it("activates only once while multiple watch subscriptions are active", () => {
    const first = service.watch("/topic/first").subscribe();
    const second = service.watch({ destination: "/topic/second" }).subscribe();

    expect(service.activate).toHaveBeenCalledOnce();

    first.unsubscribe();
    second.unsubscribe();
  });

  it("disconnects after the last watch subscription ends and the grace period passes", () => {
    const subscription = service.watch("/topic/test").subscribe();
    subscription.unsubscribe();

    vi.advanceTimersByTime(9999);
    expect(service.deactivate).not.toHaveBeenCalled();

    vi.advanceTimersByTime(1);
    expect(service.deactivate).toHaveBeenCalledOnce();
  });

  it("cancels the pending disconnect when a watch subscription resumes", () => {
    const first = service.watch("/topic/test").subscribe();
    first.unsubscribe();
    vi.advanceTimersByTime(5000);

    const second = service.watch("/topic/test").subscribe();
    vi.advanceTimersByTime(10000);

    expect(service.deactivate).not.toHaveBeenCalled();
    expect(service.activate).toHaveBeenCalledOnce();
    second.unsubscribe();
  });
});
