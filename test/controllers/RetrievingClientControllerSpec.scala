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

package controllers

import base.SpecBase
import models.ClientListDownloadResult
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.EuVatRefundsService
import uk.gov.hmrc.http.HeaderCarrier
import views.html.RetrievingClientView

import scala.concurrent.Future

class RetrievingClientControllerSpec extends SpecBase with MockitoSugar {

  "RetrievingClientController" - {

    "must return OK and display the loading page" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, routes.RetrievingClientController.onPageLoad().url)
        val result = route(application, request).value

        val view = application.injector.instanceOf[RetrievingClientView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view()(request, messages(application)).toString
      }
    }

    "must display the correct loading page content" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, routes.RetrievingClientController.onPageLoad().url)
        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) must include("Finding your client list")
        contentAsString(result) must include("Wait a few moments while we find your clients.")
        contentAsString(result) must include("Do not refresh this page or use your browser")
      }
    }

    "must include the Refresh header pointing to start" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, routes.RetrievingClientController.onPageLoad().url)
        val result = route(application, request).value

        status(result) mustEqual OK
        header("Refresh", result) mustEqual Some(
          s"0; url=${routes.RetrievingClientController.start().url}"
        )
      }
    }

    "must redirect to Manage EU VAT Claim when download succeeds" in {
      val mockService = mock[EuVatRefundsService]

      when(mockService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.Succeeded))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(bind[EuVatRefundsService].toInstance(mockService))
        .build()

      running(application) {
        val request = FakeRequest(GET, routes.RetrievingClientController.start().url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(routes.ManageEuvatClaimController.onPageLoad().url)
      }
    }

    "must redirect to the failed page when download fails" in {
      val mockService = mock[EuVatRefundsService]

      when(mockService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.Failed))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(bind[EuVatRefundsService].toInstance(mockService))
        .build()

      running(application) {
        val request = FakeRequest(GET, routes.RetrievingClientController.start().url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(routes.JourneyRecoveryController.onPageLoad().url)
      }
    }

    "must redirect to the pending page when download remains in progress" in {
      val mockService = mock[EuVatRefundsService]

      when(mockService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.Pending))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(bind[EuVatRefundsService].toInstance(mockService))
        .build()

      running(application) {
        val request = FakeRequest(GET, routes.RetrievingClientController.start().url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(routes.JourneyRecoveryController.onPageLoad().url)
      }
    }

    "must redirect to system error when the service returns SystemError" in {
      val mockService = mock[EuVatRefundsService]

      when(mockService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.SystemError))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(bind[EuVatRefundsService].toInstance(mockService))
        .build()

      running(application) {
        val request = FakeRequest(GET, routes.RetrievingClientController.start().url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(routes.JourneyRecoveryController.onPageLoad().url)
      }
    }

    "must redirect to system error when the service fails" in {
      val mockService = mock[EuVatRefundsService]

      when(mockService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("Backend unavailable")))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(bind[EuVatRefundsService].toInstance(mockService))
        .build()

      running(application) {
        val request = FakeRequest(GET, routes.RetrievingClientController.start().url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(routes.JourneyRecoveryController.onPageLoad().url)
      }
    }
  }
}
