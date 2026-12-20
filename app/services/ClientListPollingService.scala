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

package services

import config.FrontendAppConfig
import models.ClientListStatus
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class MaximumRetriesExceededException extends RuntimeException("Maximum Retries exceeded in Client List Download.")

enum ClientListPollingResult {
  case Succeeded
  case CheckAgain(nextAttempt: Int)
}

class ClientListPollingService @Inject() (euVatRefundsService: EuVatRefundsService, appConfig: FrontendAppConfig)(implicit ec: ExecutionContext) {

  def checkStatus(attempt: Int)(implicit hc: HeaderCarrier): Future[ClientListPollingResult] =
    euVatRefundsService.getClientListDownloadStatus().map { response =>
      response.status match {
        case ClientListStatus.Succeeded => ClientListPollingResult.Succeeded
        case ClientListStatus.InProgress if attempt < appConfig.browserPollingMaxAttempts =>
          ClientListPollingResult.CheckAgain(attempt + 1)
        case ClientListStatus.InProgress | ClientListStatus.Failed => throw new MaximumRetriesExceededException
        case ClientListStatus.InitiateDownload =>
          throw new IllegalStateException("Client list download is no longer in progress and needs to be started again")
      }
    }
}
