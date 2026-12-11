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
import { Component, OnInit } from "@angular/core";
import { NavigationEnd, Router } from "@angular/router";

@Component({
  selector: "help-panel",
  templateUrl: "./help.component.html",
  styleUrls: ["./help.component.css"],
})
export class HelpComponent implements OnInit {
  menuState = "collapsed";
  text: string | undefined;
  previousPath: string | undefined;

  static preparePreviousPath(url: string) {
    const pos = url.indexOf("/", 1);
    return pos > 0 ? url.substring(0, pos) : url;
  }

  constructor(private router: Router) {}

  ngOnInit() {
    this.router.events.subscribe((event: NavigationEnd) => {
      const url = event.url;
      if (
        event instanceof NavigationEnd &&
        url.indexOf(this.previousPath) === -1
      ) {
        console.debug("fetch help:", url);
        this.text = url;
        this.previousPath = HelpComponent.preparePreviousPath(url);
      }
    });
  }

  toggleState() {
    this.menuState === "collapsed"
      ? (this.menuState = "expanded")
      : (this.menuState = "collapsed");
  }

  toggleMaximized() {
    console.debug("max");
    this.menuState === "maximized"
      ? (this.menuState = "expanded")
      : (this.menuState = "maximized");
  }
}
