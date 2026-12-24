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
import models.ClientListDownloadResult
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.http.HeaderCarrier
import views.html.RetrievingClientView

import scala.concurrent.Future

class FindingClientListControllerSpec extends SpecBase with MockitoSugar {

  private val findingClientListUrl = "/manage-eu-vat/agent/finding-client-list"
  private val startUrl = "/manage-eu-vat/agent/finding-client-list/start"
  private val journeyRecovery = "/manage-eu-vat/there-is-a-problem"
  private val identifierValue = "999900108"

  "FindingClientListController" - {

    "must return OK and display the loading page" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, findingClientListUrl)
        val result = route(application, request).value
        val view = application.injector.instanceOf[RetrievingClientView]

        println(s"Finding URL: $findingClientListUrl")
        println(s"Start URL: $startUrl")

        status(result) mustEqual OK
        contentAsString(result) mustEqual view()(request, messages(application)).toString
      }
    }

    "must display the correct loading page content" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, findingClientListUrl)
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
        val request = FakeRequest(GET, findingClientListUrl)
        val result = route(application, request).value

        status(result) mustEqual OK
        header("Refresh", result) mustEqual Some(s"0; url=$startUrl")
      }
    }

    "must redirect to Manage EU VAT Claim when download succeeds" in {
      when(mockEuVatRefundsService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.Succeeded))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, startUrl)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(
          controllers.agents.routes.ManageEuvatClaimController.onPageLoad(identifierValue).url
        )
      }
    }

    "must redirect to journey recovery when download fails" in {
      when(mockEuVatRefundsService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.Failed))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, startUrl)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(journeyRecovery)
      }
    }

    "must redirect to journey recovery when download is pending" in {
      when(mockEuVatRefundsService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.Pending))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, startUrl)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(journeyRecovery)
      }
    }

    "must redirect to journey recovery when service returns SystemError" in {
      when(mockEuVatRefundsService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.SystemError))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, startUrl)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(journeyRecovery)
      }
    }

    "must redirect to journey recovery when service throws an exception" in {
      when(mockEuVatRefundsService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("Backend unavailable")))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, startUrl)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(journeyRecovery)
      }
    }
  }
}