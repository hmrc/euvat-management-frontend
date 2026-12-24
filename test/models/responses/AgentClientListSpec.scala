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

import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.Json

class AgentClientListSpec extends AnyWordSpec with Matchers {

  "AgentClientList JSON" should {
    "serialize and deserialize clients with and without optional fields" in {
      val response = AgentClientList(
        List(
          AgentClient(Some("Client name"), "001234567", Some("reference")),
          AgentClient(None, "987654321", None)
        ),
        5
      )
      val json = Json.obj(
        "clients" -> Json.arr(
          Json.obj("clientName"            -> "Client name", "vatRegistrationNumber" -> "001234567", "clientReference" -> "reference"),
          Json.obj("vatRegistrationNumber" -> "987654321")
        ),
        "totalCount" -> 5
      )

      Json.toJson(response) mustEqual json
      json.as[AgentClientList] mustEqual response
    }

    "reject a client without a VAT registration number" in {
      val json = Json.obj("clients" -> Json.arr(Json.obj("clientName" -> "Client name")), "totalCount" -> 1)

      json.validate[AgentClientList].isError mustBe true
    }
  }
}
