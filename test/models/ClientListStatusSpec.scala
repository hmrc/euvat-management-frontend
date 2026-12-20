/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package models

import base.SpecBase
import play.api.libs.json.{JsString, Json}

class ClientListStatusSpec extends SpecBase {

  "ClientListStatus" - {

    "must return the correct string values" in {
      ClientListStatus.InitiateDownload.asString mustEqual "-1"
      ClientListStatus.InProgress.asString mustEqual "0"
      ClientListStatus.Succeeded.asString mustEqual "1"
      ClientListStatus.Failed.asString mustEqual "2"
    }

    "must convert valid strings to ClientListStatus" in {
      ClientListStatus.fromString("-1") mustEqual Some(ClientListStatus.InitiateDownload)
      ClientListStatus.fromString("0") mustEqual Some(ClientListStatus.InProgress)
      ClientListStatus.fromString("1") mustEqual Some(ClientListStatus.Succeeded)
      ClientListStatus.fromString("2") mustEqual Some(ClientListStatus.Failed)
    }

    "must return None for an invalid string" in {
      ClientListStatus.fromString("99") mustEqual None
      ClientListStatus.fromString("invalid") mustEqual None
      ClientListStatus.fromString("") mustEqual None
    }

    "must read valid JSON statuses" in {
      JsString("-1").as[ClientListStatus] mustEqual ClientListStatus.InitiateDownload
      JsString("0").as[ClientListStatus] mustEqual ClientListStatus.InProgress
      JsString("1").as[ClientListStatus] mustEqual ClientListStatus.Succeeded
      JsString("2").as[ClientListStatus] mustEqual ClientListStatus.Failed
    }

    "must reject invalid JSON status values" in {
      JsString("99").validate[ClientListStatus].isError mustBe true
      JsString("invalid").validate[ClientListStatus].isError mustBe true
      JsString("").validate[ClientListStatus].isError mustBe true
    }

    "must reject non-string JSON values" in {
      Json.parse("1").validate[ClientListStatus].isError mustBe true
      Json.parse("null").validate[ClientListStatus].isError mustBe true
      Json.parse("true").validate[ClientListStatus].isError mustBe true
      Json.parse("{}").validate[ClientListStatus].isError mustBe true
    }

    "must write ClientListStatus as JSON strings" in {
      Json.toJson[ClientListStatus](ClientListStatus.InitiateDownload) mustEqual JsString("-1")
      Json.toJson[ClientListStatus](ClientListStatus.InProgress) mustEqual JsString("0")
      Json.toJson[ClientListStatus](ClientListStatus.Succeeded) mustEqual JsString("1")
      Json.toJson[ClientListStatus](ClientListStatus.Failed) mustEqual JsString("2")
    }

    "must support JSON round-trip serialization" in {
      val statuses = List(
        ClientListStatus.InitiateDownload,
        ClientListStatus.InProgress,
        ClientListStatus.Succeeded,
        ClientListStatus.Failed
      )

      statuses.foreach { status =>
        Json.toJson[ClientListStatus](status).as[ClientListStatus] mustEqual status
      }
    }
  }
}
