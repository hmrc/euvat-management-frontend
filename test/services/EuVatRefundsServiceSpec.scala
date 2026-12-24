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
import connectors.EuVatRefundsConnector
import models.{ClientListDownloadResult, ClientListStatus}
import models.responses.{ClientListDownloadStatusResponse, ProcessWaitTimes}
import org.apache.pekko.actor.ActorSystem
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, times, verify, when}
import org.scalatest.BeforeAndAfterAll
import org.scalatest.concurrent.ScalaFutures
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class EuVatRefundsServiceSpec extends SpecBase with MockitoSugar with ScalaFutures with BeforeAndAfterAll {

  implicit val ec: ExecutionContext = ExecutionContext.global
  implicit val hc: HeaderCarrier = HeaderCarrier()

  private val actorSystem = ActorSystem("EuVatRefundsServiceSpec")

  private val waitTimes = ProcessWaitTimes(
    browserInvocationInterval = 1,
    businessServiceIntervals  = List(1, 1)
  )

  private def response(status: ClientListStatus): ClientListDownloadStatusResponse =
    ClientListDownloadStatusResponse(status)

  private def setup(): (EuVatRefundsService, EuVatRefundsConnector, FrontendAppConfig) = {
    val connector = mock[EuVatRefundsConnector]
    val config = mock[FrontendAppConfig]
    val service = new EuVatRefundsService(connector, config, actorSystem)
    (service, connector, config)
  }

  override protected def afterAll(): Unit = {
    actorSystem.terminate()
    super.afterAll()
  }

  "EuVatRefundsService.getClientListDownloadStatus" - {

    "must return the response from the connector" in {
      val (service, connector, _) = setup()
      val expected = response(ClientListStatus.Succeeded)

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(Future.successful(expected))

      service.getClientListDownloadStatus()(hc).futureValue mustEqual expected
    }

    "must propagate connector failures" in {
      val (service, connector, _) = setup()
      val failure = new RuntimeException("Status retrieval failed")

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(Future.failed(failure))

      service.getClientListDownloadStatus()(hc).failed.futureValue mustEqual failure
    }
  }

  "EuVatRefundsService.initiateClientDownload" - {

    "must return process wait times from the connector" in {
      val (service, connector, _) = setup()

      when(connector.initiateClientDownload()(any[HeaderCarrier]()))
        .thenReturn(Future.successful(waitTimes))

      service.initiateClientDownload()(hc).futureValue mustEqual waitTimes
    }

    "must propagate connector failures" in {
      val (service, connector, _) = setup()
      val failure = new RuntimeException("Download initiation failed")

      when(connector.initiateClientDownload()(any[HeaderCarrier]()))
        .thenReturn(Future.failed(failure))

      service.initiateClientDownload()(hc).failed.futureValue mustEqual failure
    }
  }

  "EuVatRefundsService.checkClientListDownload" - {

    "must initiate download when initial status is InitiateDownload" in {
      val (service, connector, _) = setup()

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InitiateDownload)),
          Future.successful(response(ClientListStatus.Succeeded))
        )

      when(connector.initiateClientDownload()(any[HeaderCarrier]()))
        .thenReturn(Future.successful(waitTimes))

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Succeeded

      verify(connector, times(1)).initiateClientDownload()(any[HeaderCarrier]())
      verify(connector, times(2)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must use default intervals when initial status is InProgress" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1, 1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.Succeeded))
        )

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Succeeded

      verify(connector, never()).initiateClientDownload()(any[HeaderCarrier]())
      verify(connector, times(2)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must return Succeeded when initial status is Succeeded" in {
      val (service, connector, _) = setup()

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(Future.successful(response(ClientListStatus.Succeeded)))

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Succeeded

      verify(connector, never()).initiateClientDownload()(any[HeaderCarrier]())
      verify(connector, times(1)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must return Failed when initial status is Failed" in {
      val (service, connector, _) = setup()

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(Future.successful(response(ClientListStatus.Failed)))

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Failed

      verify(connector, never()).initiateClientDownload()(any[HeaderCarrier]())
      verify(connector, times(1)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must stop polling when download succeeds" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1, 1, 1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.Succeeded))
        )

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Succeeded

      verify(connector, times(2)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must stop polling when download fails" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1, 1, 1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.Failed))
        )

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Failed

      verify(connector, times(2)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must continue polling when status remains InProgress" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1, 1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.Succeeded))
        )

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Succeeded

      verify(connector, times(3)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must continue polling when status changes to InitiateDownload before intervals are exhausted" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1, 1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.InitiateDownload)),
          Future.successful(response(ClientListStatus.Succeeded))
        )

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Succeeded

      verify(connector, never()).initiateClientDownload()(any[HeaderCarrier]())
      verify(connector, times(3)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must return SystemError when polling ends with InitiateDownload" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.InitiateDownload))
        )

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.SystemError

      verify(connector, times(2)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must return Pending when download remains InProgress after final polling" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.InProgress))
        )

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Pending

      verify(connector, times(3)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must return Succeeded when final check succeeds" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.Succeeded))
        )

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Succeeded

      verify(connector, times(3)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must return Failed when final check fails" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.Failed))
        )

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.Failed

      verify(connector, times(3)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must return SystemError when final check returns InitiateDownload" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.InProgress)),
          Future.successful(response(ClientListStatus.InitiateDownload))
        )

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.SystemError

      verify(connector, times(3)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must return SystemError when browser invocation interval is invalid" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(0)
      when(config.businessServiceIntervals).thenReturn(List(1, 1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(Future.successful(response(ClientListStatus.InProgress)))

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.SystemError

      verify(connector, times(1)).getClientListDownloadStatus()(any[HeaderCarrier]())
    }

    "must return SystemError when business service intervals contain invalid values" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1, -1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(Future.successful(response(ClientListStatus.InProgress)))

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.SystemError
    }

    "must return SystemError when business service intervals are empty" in {
      val (service, connector, config) = setup()

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List.empty[Int])

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(Future.successful(response(ClientListStatus.InProgress)))

      service.checkClientListDownload()(hc).futureValue mustEqual ClientListDownloadResult.SystemError
    }

    "must propagate status retrieval failures" in {
      val (service, connector, _) = setup()
      val failure = new RuntimeException("Backend unavailable")

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(Future.failed(failure))

      service.checkClientListDownload()(hc).failed.futureValue mustEqual failure
    }

    "must propagate download initiation failures" in {
      val (service, connector, _) = setup()
      val failure = new RuntimeException("Download initiation failed")

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(Future.successful(response(ClientListStatus.InitiateDownload)))

      when(connector.initiateClientDownload()(any[HeaderCarrier]()))
        .thenReturn(Future.failed(failure))

      service.checkClientListDownload()(hc).failed.futureValue mustEqual failure
    }

    "must propagate polling failures" in {
      val (service, connector, config) = setup()
      val failure = new RuntimeException("Polling failed")

      when(config.browserInvocationInterval).thenReturn(1)
      when(config.businessServiceIntervals).thenReturn(List(1))

      when(connector.getClientListDownloadStatus()(any[HeaderCarrier]()))
        .thenReturn(
          Future.successful(response(ClientListStatus.InProgress)),
          Future.failed(failure)
        )

      service.checkClientListDownload()(hc).failed.futureValue mustEqual failure
    }
  }
}
