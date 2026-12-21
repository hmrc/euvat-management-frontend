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

package controllers.traders

import base.SpecBase
import config.FrontendAppConfig
import models.responses.{LatestApplication, LatestApplicationResponse}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import views.html.ManageEuvatClaimView

import java.time.LocalDateTime
import scala.concurrent.Future

class ManageEuvatClaimControllerSpec extends SpecBase with MockitoSugar {

  private val clientVrn = "123456789"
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

  "must return OK and the correct view for a GET for a trader" in {
    val application = applicationBuilder().build()
    val response = LatestApplicationResponse(
      applications     = List(latestApplication),
      totalApplication = 1
    )
    when(mockEuVatRefundsService.getLatestApplications(any())(any()))
      .thenReturn(Future.successful(LatestApplicationResponse(applications = List(latestApplication), totalApplication = 1)))

    running(application) {
      val request = FakeRequest(GET, controllers.traders.routes.ManageEuvatClaimController.onPageLoad(clientVrn).url)
      val result = route(application, request).value
      val config = application.injector.instanceOf[FrontendAppConfig]
      val view = application.injector.instanceOf[ManageEuvatClaimView]

      status(result) mustEqual OK
      contentAsString(result) mustEqual view(config, List(latestApplication), "trader", "123456789")(request, messages(application)).toString
    }
  }

  "must return OK and the correct view for a GET for a agent" in {
    val application = applicationBuilder().build()
    val response = LatestApplicationResponse(
      applications     = List(latestApplication),
      totalApplication = 1
    )
    when(mockEuVatRefundsService.getLatestApplications(any())(any()))
      .thenReturn(Future.successful(LatestApplicationResponse(applications = List(latestApplication), totalApplication = 1)))

    running(application) {
      val request = FakeRequest(GET, controllers.agents.routes.ManageEuvatClaimController.onPageLoad(clientVrn).url)
      val result = route(application, request).value
      val config = application.injector.instanceOf[FrontendAppConfig]
      val view = application.injector.instanceOf[ManageEuvatClaimView]

      status(result) mustEqual OK
      contentAsString(result) mustEqual view(config, List(latestApplication), "trader", "123456789")(request, messages(application)).toString
    }
  }

  "must return journey recovery page if service method returning null" in {
    val application = applicationBuilder().build()

    when(mockEuVatRefundsService.getLatestApplications(any())(any()))
      .thenReturn(Future.successful(null))

    running(application) {
      val request = FakeRequest(GET, controllers.traders.routes.ManageEuvatClaimController.onPageLoad(clientVrn).url)
      val result = route(application, request).value
      val config = application.injector.instanceOf[FrontendAppConfig]
      val view = application.injector.instanceOf[ManageEuvatClaimView]

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
    }
  }

}
