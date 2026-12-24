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

import play.api.libs.json.{JsError, JsString, JsSuccess, Reads, Writes}

sealed trait ClientListStatus { val asString: String }

object ClientListStatus {
  case object InitiateDownload extends ClientListStatus { val asString = "-1" }
  case object InProgress       extends ClientListStatus { val asString = "0" }
  case object Succeeded        extends ClientListStatus { val asString = "1" }
  case object Failed           extends ClientListStatus { val asString = "2" }

  def fromString(value: String): Option[ClientListStatus] =
    value match {
      case InitiateDownload.asString => Some(InitiateDownload)
      case InProgress.asString       => Some(InProgress)
      case Succeeded.asString        => Some(Succeeded)
      case Failed.asString           => Some(Failed)
      case _                         => None
    }

  implicit val reads: Reads[ClientListStatus] = Reads { json =>
    json.validate[String].flatMap { value =>
      fromString(value) match {
        case Some(status) => JsSuccess(status)
        case None         => JsError(s"Invalid ClientListStatus: $value")
      }
    }
  }

  implicit val writes: Writes[ClientListStatus] =
    Writes(status => JsString(status.asString))
}
