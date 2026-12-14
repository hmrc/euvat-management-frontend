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

package models.requests

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.Json

class LatestApplicationRequestSpec extends AnyWordSpec with Matchers {

  "LatestApplicationRequest" should {
    "create a request with correct values" in {
      val request = LatestApplicationRequest(
        applicantVatRegNumber = "123456789",
        refundingCountry      = None,
        maxNumber             = 100
      )

      request.applicantVatRegNumber shouldBe "123456789"
      request.refundingCountry      shouldBe None
      request.maxNumber             shouldBe 100
    }

    "use default values" in {

      val request = LatestApplicationRequest(
        applicantVatRegNumber = "123456789",
        refundingCountry      = None
      )

      request.maxNumber shouldBe 10000
      request.orderBy   shouldBe Some(0)
      request.sortOrder shouldBe Some("ASC")
      request.startAt   shouldBe Some(0)
    }

    "serialize request to JSON" in {
      val request = LatestApplicationRequest(
        applicantVatRegNumber = "123456789",
        refundingCountry      = Some("DE")
      )

      val json = Json.toJson(request)
      (json \ "applicantVatRegNumber").as[String] shouldBe "123456789"
      (json \ "refundingCountry").as[String]      shouldBe "DE"
    }

    "deserialize JSON into request" in {
      val json = Json.obj(
        "applicantVatRegNumber" -> "123456789",
        "refundingCountry"      -> "DE",
        "startDate"             -> null,
        "endDate"               -> null,
        "representativeId"      -> null,
        "maxNumber"             -> 100,
        "orderBy"               -> 0,
        "sortOrder"             -> "ASC",
        "startAt"               -> 0
      )

      val request = json.as[LatestApplicationRequest]

      request.applicantVatRegNumber shouldBe "123456789"
      request.refundingCountry      shouldBe Some("DE")
      request.maxNumber             shouldBe 100
    }
  }
}
