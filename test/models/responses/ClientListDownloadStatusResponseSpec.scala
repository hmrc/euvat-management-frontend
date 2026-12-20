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

package models.responses

import base.SpecBase
import models.ClientListStatus
import play.api.libs.json.Json

class ClientListDownloadStatusResponseSpec extends SpecBase {

  "ClientListDownloadStatusResponse" - {

    "must read all valid client list statuses" in {
      Json.parse("""{"status":"-1"}""").as[ClientListDownloadStatusResponse] mustEqual
        ClientListDownloadStatusResponse(ClientListStatus.InitiateDownload)

      Json.parse("""{"status":"0"}""").as[ClientListDownloadStatusResponse] mustEqual
        ClientListDownloadStatusResponse(ClientListStatus.InProgress)

      Json.parse("""{"status":"1"}""").as[ClientListDownloadStatusResponse] mustEqual
        ClientListDownloadStatusResponse(ClientListStatus.Succeeded)

      Json.parse("""{"status":"2"}""").as[ClientListDownloadStatusResponse] mustEqual
        ClientListDownloadStatusResponse(ClientListStatus.Failed)
    }

    "must write all client list statuses as JSON" in {
      Json.toJson(ClientListDownloadStatusResponse(ClientListStatus.InitiateDownload)) mustEqual Json.obj("status" -> "-1")
      Json.toJson(ClientListDownloadStatusResponse(ClientListStatus.InProgress)) mustEqual Json.obj("status" -> "0")
      Json.toJson(ClientListDownloadStatusResponse(ClientListStatus.Succeeded)) mustEqual Json.obj("status" -> "1")
      Json.toJson(ClientListDownloadStatusResponse(ClientListStatus.Failed)) mustEqual Json.obj("status" -> "2")
    }

    "must reject an unknown status" in {
      Json
        .parse("""{"status":"99"}""")
        .validate[ClientListDownloadStatusResponse]
        .isError mustBe true
    }

    "must reject a missing status" in {
      Json
        .parse("""{}""")
        .validate[ClientListDownloadStatusResponse]
        .isError mustBe true
    }

    "must reject a numeric status" in {
      Json
        .parse("""{"status":1}""")
        .validate[ClientListDownloadStatusResponse]
        .isError mustBe true
    }

    "must reject a null status" in {
      Json
        .parse("""{"status":null}""")
        .validate[ClientListDownloadStatusResponse]
        .isError mustBe true
    }

    "must support JSON round-trip serialization" in {
      val statuses = List(
        ClientListStatus.InitiateDownload,
        ClientListStatus.InProgress,
        ClientListStatus.Succeeded,
        ClientListStatus.Failed
      )

      statuses.foreach { status =>
        val response = ClientListDownloadStatusResponse(status)
        Json.toJson(response).as[ClientListDownloadStatusResponse] mustEqual response
      }
    }
  }
}
