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

import base.SpecBase
import config.FrontendAppConfig
import models.ClientListStatus
import models.responses.ClientListDownloadStatusResponse
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class ClientListPollingServiceSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global
  implicit val hc: HeaderCarrier = HeaderCarrier()

  private def serviceReturning(response: Future[ClientListDownloadStatusResponse]): ClientListPollingService = {
    val euVatRefundsService = mock[EuVatRefundsService]
    val appConfig = mock[FrontendAppConfig]
    when(euVatRefundsService.getClientListDownloadStatus()(any[HeaderCarrier]())).thenReturn(response)
    when(appConfig.browserPollingMaxAttempts).thenReturn(8)
    new ClientListPollingService(euVatRefundsService, appConfig)
  }

  private def serviceWithStatus(status: ClientListStatus): ClientListPollingService =
    serviceReturning(Future.successful(ClientListDownloadStatusResponse(status)))

  "ClientListPollingService.checkStatus" - {

    "must ask for another check while in progress on attempts 1 to 7" in {
      val service = serviceWithStatus(ClientListStatus.InProgress)

      (1 to 7).foreach { attempt =>
        service.checkStatus(attempt).futureValue mustEqual ClientListPollingResult.CheckAgain(attempt + 1)
      }
    }

    "must raise an exception when still in progress on attempt 8" in {
      val error = serviceWithStatus(ClientListStatus.InProgress).checkStatus(8).failed.futureValue

      error mustBe a[MaximumRetriesExceededException]
      error.getMessage mustEqual "Maximum Retries exceeded in Client List Download."
    }

    "must return Succeeded, including on the last attempt" in {
      val service = serviceWithStatus(ClientListStatus.Succeeded)

      service.checkStatus(1).futureValue mustEqual ClientListPollingResult.Succeeded
      service.checkStatus(8).futureValue mustEqual ClientListPollingResult.Succeeded
    }

    "must raise an exception straight away when the download has failed" in {
      serviceWithStatus(ClientListStatus.Failed).checkStatus(1).failed.futureValue mustBe a[MaximumRetriesExceededException]
    }

    "must raise a different exception when the download needs to be started again" in {
      serviceWithStatus(ClientListStatus.InitiateDownload).checkStatus(1).failed.futureValue mustBe an[IllegalStateException]
    }

    "must propagate an error from the status call" in {
      val failure = new RuntimeException("boom")

      serviceReturning(Future.failed(failure)).checkStatus(1).failed.futureValue mustEqual failure
    }
  }
}
