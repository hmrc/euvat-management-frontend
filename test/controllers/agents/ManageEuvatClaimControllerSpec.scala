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

package controllers.agents

import base.SpecBase
import config.FrontendAppConfig
import controllers.actions.*
import models.responses.{LatestApplication, LatestApplicationResponse, TraderKnownFactsResponse}
import services.EuVatRefundsService
import play.api.inject.guice.GuiceApplicationBuilder
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import views.html.ManageEuvatClaimView

import java.time.LocalDateTime
import scala.concurrent.Future

class ManageEuvatClaimControllerSpec extends SpecBase with MockitoSugar {

  private val clientVrn = "123456789"
  private val clientName = "Acme Trading Ltd"
  private val latestApplication = LatestApplication(
    applicationId = 1001L,
    refundingCountryCode = "DE",
    periodStartDate = LocalDateTime.parse("2025-01-01T00:00:00"),
    periodEndDate = LocalDateTime.parse("2025-10-31T00:00:00"),
    applicationNumber = "XI0000000001437932",
    applicationStatus = Some("D"),
    submissionStatus = None,
    applicationVersion = LocalDateTime.parse("2025-11-01T10:00:00")
  )

  private def agentApplicationBuilder(): GuiceApplicationBuilder =
    new GuiceApplicationBuilder()
      .overrides(
        bind[DataRequiredAction].to[DataRequiredActionImpl],
        bind[IdentifierAction].to[FakeAgentIdentifierAction],
        bind[DataRetrievalAction].toInstance(new FakeAgentDataRetrievalAction(None)),
        bind[EuVatRefundsService].toInstance(mockEuVatRefundsService)
      )

  "must return OK and the correct view for a GET for an agent" in {
    val application = agentApplicationBuilder()
      .build()

    when(mockEuVatRefundsService.getLatestApplications(any())(any()))
      .thenReturn(Future.successful(LatestApplicationResponse(applications = List(latestApplication), totalApplication = 1)))
    when(mockEuVatRefundsService.getTraderKnownFacts(any())(any()))
      .thenReturn(Future.successful(TraderKnownFactsResponse(traderName = Some(clientName))))

    running(application) {
      val request = FakeRequest(GET, controllers.agents.routes.ManageEuvatClaimController.onPageLoad(clientVrn).url)
      val result = route(application, request).value
      val config = application.injector.instanceOf[FrontendAppConfig]
      val view = application.injector.instanceOf[ManageEuvatClaimView]

      status(result) mustEqual OK
      contentAsString(result) mustEqual view(config, List(latestApplication), clientName = Some(clientName), clientVrn = Some(clientVrn))(request, messages(application)).toString
    }
  }

  "must redirect to the unauthorised page for a GET for a non-agent" in {
    val application = applicationBuilder().build()

    running(application) {
      val request = FakeRequest(GET, controllers.agents.routes.ManageEuvatClaimController.onPageLoad(clientVrn).url)
      val result = route(application, request).value

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual controllers.routes.UnauthorisedController.onPageLoad().url
    }
  }

  "must return journey recovery page if service method returning null" in {
    val application = agentApplicationBuilder()
      .build()

    when(mockEuVatRefundsService.getLatestApplications(any())(any()))
      .thenReturn(Future.successful(null))

    running(application) {
      val request = FakeRequest(GET, controllers.agents.routes.ManageEuvatClaimController.onPageLoad(clientVrn).url)
      val result = route(application, request).value

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
    }
  }
}