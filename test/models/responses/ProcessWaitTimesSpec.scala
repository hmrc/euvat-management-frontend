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
import play.api.libs.json.Json

class ProcessWaitTimesSpec extends SpecBase {

  private val waitTimes = ProcessWaitTimes(
    browserInvocationInterval = 1000,
    businessServiceIntervals  = List(1000, 5000)
  )

  "ProcessWaitTimes" - {

    "must read valid JSON" in {
      val json = Json.parse(
        """{"browserInvocationInterval":1000,"businessServiceIntervals":[1000,5000]}"""
      )

      json.as[ProcessWaitTimes] mustEqual waitTimes
    }

    "must write valid JSON" in {
      val expectedJson = Json.obj(
        "browserInvocationInterval" -> 1000,
        "businessServiceIntervals"  -> List(1000, 5000)
      )

      Json.toJson(waitTimes) mustEqual expectedJson
    }

    "must support JSON round-trip serialization" in {
      Json.toJson(waitTimes).as[ProcessWaitTimes] mustEqual waitTimes
    }

    "must reject JSON with missing browserInvocationInterval" in {
      val json = Json.parse("""{"businessServiceIntervals":[1000,5000]}""")

      json.validate[ProcessWaitTimes].isError mustBe true
    }

    "must reject JSON with missing businessServiceIntervals" in {
      val json = Json.parse("""{"browserInvocationInterval":1000}""")

      json.validate[ProcessWaitTimes].isError mustBe true
    }

    "must reject invalid browserInvocationInterval type" in {
      val json = Json.parse(
        """{"browserInvocationInterval":"1000","businessServiceIntervals":[1000,5000]}"""
      )

      json.validate[ProcessWaitTimes].isError mustBe true
    }

    "must reject invalid businessServiceIntervals type" in {
      val json = Json.parse(
        """{"browserInvocationInterval":1000,"businessServiceIntervals":"1000,5000"}"""
      )

      json.validate[ProcessWaitTimes].isError mustBe true
    }

    "must reject non-integer values in businessServiceIntervals" in {
      val json = Json.parse(
        """{"browserInvocationInterval":1000,"businessServiceIntervals":[1000,"5000"]}"""
      )

      json.validate[ProcessWaitTimes].isError mustBe true
    }

    "must support an empty businessServiceIntervals list" in {
      val json = Json.parse(
        """{"browserInvocationInterval":1000,"businessServiceIntervals":[]}"""
      )

      json.as[ProcessWaitTimes] mustEqual ProcessWaitTimes(1000, List.empty[Int])
    }
  }
}
