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

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.Json

import java.time.LocalDateTime

class LatestApplicationResponseSpec extends AnyWordSpec with Matchers {

  private val latestApplication = LatestApplication(
    applicationId        = 1001L,
    refundingCountryCode = "DE",
    periodStartDate      = LocalDateTime.parse("2025-01-01T00:00:00"),
    periodEndDate        = LocalDateTime.parse("2025-10-31T00:00:00"),
    applicationNumber    = "XI0000000001437932",
    applicationStatus    = Some("D"),
    submissionStatus     = None,
    applicationVersion   = LocalDateTime.parse("2025-11-01T10:00:00")
  )

  "LatestApplicationResponse" should {

    "create a response with applications" in {
      val response = LatestApplicationResponse(
        applications     = List(latestApplication),
        totalApplication = 1
      )

      response.applications.size shouldBe 1
      response.totalApplication  shouldBe 1
    }

    "return an empty application list" in {
      val response = LatestApplicationResponse(
        applications     = List.empty,
        totalApplication = 0
      )

      response.applications     shouldBe empty
      response.totalApplication shouldBe 0
    }

    "return correct application details" in {
      latestApplication.applicationId        shouldBe 1001L
      latestApplication.refundingCountryCode shouldBe "DE"
      latestApplication.applicationNumber    shouldBe "XI0000000001437932"
    }

    "return correct application status" in {
      latestApplication.applicationStatus shouldBe Some("D")
      latestApplication.submissionStatus  shouldBe None
    }

    "serialize response to JSON" in {
      val response = LatestApplicationResponse(
        applications     = List(latestApplication),
        totalApplication = 1
      )

      val json = Json.toJson(response)
      (json \ "totalApplication").as[Int]                      shouldBe 1
      (json \ "applications").as[List[LatestApplication]].size shouldBe 1
    }

    "deserialize JSON into response" in {
      val response = LatestApplicationResponse(
        applications     = List(latestApplication),
        totalApplication = 1
      )

      val json = Json.toJson(response)
      val result = json.as[LatestApplicationResponse]

      result.totalApplication                shouldBe 1
      result.applications.head.applicationId shouldBe 1001L
    }
  }
}
