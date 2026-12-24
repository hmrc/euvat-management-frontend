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

class SingleMarketIndicatorSpec extends AnyWordSpec with Matchers {

  "SingleMarketIndicator" should {

    "serialize response to JSON" in {
      val response = SingleMarketIndicator(Some(1))

      val json = Json.toJson(response)
      (json \ "singleMarketIndicator").asOpt[Int] shouldBe Option(1)
    }

    "deserialize JSON into response" in {
      val response = SingleMarketIndicator(Some(1))

      val json = Json.toJson(response)
      val result = json.as[SingleMarketIndicator]

      result.singleMarketIndicator shouldBe Option(1)
    }
  }
}
