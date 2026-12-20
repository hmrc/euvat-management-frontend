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
import services.{ClientListPollingResult, ClientListPollingService, MaximumRetriesExceededException}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.http.HeaderCarrier
import views.html.{ClientListNotFoundView, RetrievingClientView}

import scala.concurrent.Future

class FindingClientListControllerSpec extends SpecBase with MockitoSugar {

  private val findingClientListUrl = "/manage-eu-vat/agent/finding-client-list"
  private val startUrl = "/manage-eu-vat/agent/finding-client-list/start"
  private val clientListNotFound = "/manage-eu-vat/agent/client-list-not-found"
  private def pollUrl(attempt: Int): String = s"/manage-eu-vat/agent/finding-client-list/poll?attempt=$attempt"
  private val identifierValue = "999900108"

  "FindingClientListController" - {

    "must return OK and display the loading page" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, findingClientListUrl)
        val result = route(application, request).value
        val view = application.injector.instanceOf[RetrievingClientView]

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

    "must redirect to Client list not found when download fails" in {
      when(mockEuVatRefundsService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.Failed))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, startUrl)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(clientListNotFound)
      }
    }

    "must show the waiting page and start browser polling when download is pending" in {
      when(mockEuVatRefundsService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.Pending))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, startUrl)
        val result = route(application, request).value

        status(result) mustEqual OK
        header("Refresh", result) mustEqual Some(s"15; url=${pollUrl(1)}")
      }
    }

    "must redirect to Client list not found when service returns SystemError" in {
      when(mockEuVatRefundsService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.successful(ClientListDownloadResult.SystemError))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, startUrl)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(clientListNotFound)
      }
    }

    "must redirect to Client list not found when service throws an exception" in {
      when(mockEuVatRefundsService.checkClientListDownload()(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("Backend unavailable")))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, startUrl)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result) mustEqual Some(clientListNotFound)
      }
    }

    "poll" - {

      def applicationWith(attempt: Int, result: Future[ClientListPollingResult]) = {
        val mockPollingService = mock[ClientListPollingService]
        when(mockPollingService.checkStatus(eqTo(attempt))(any[HeaderCarrier])).thenReturn(result)

        applicationBuilder(userAnswers = Some(emptyUserAnswers))
          .overrides(bind[ClientListPollingService].toInstance(mockPollingService))
          .build()
      }

      "must show the waiting page again and schedule the next check while in progress" in {
        val application = applicationWith(1, Future.successful(ClientListPollingResult.CheckAgain(2)))

        running(application) {
          val result = route(application, FakeRequest(GET, pollUrl(1))).value

          status(result) mustEqual OK
          contentAsString(result) must include("Finding your client list")
          header("Refresh", result) mustEqual Some(s"15; url=${pollUrl(2)}")
        }
      }

      "must redirect to Manage EU VAT Claim when the download succeeds" in {
        val application = applicationWith(3, Future.successful(ClientListPollingResult.Succeeded))

        running(application) {
          val result = route(application, FakeRequest(GET, pollUrl(3))).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result) mustEqual Some(
            controllers.agents.routes.ManageEuvatClaimController.onPageLoad(identifierValue).url
          )
        }
      }

      "must redirect to Client list not found when polling raises an exception" in {
        val application = applicationWith(8, Future.failed(new MaximumRetriesExceededException))

        running(application) {
          val result = route(application, FakeRequest(GET, pollUrl(8))).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result) mustEqual Some(clientListNotFound)
        }
      }
    }

    "Client list not found page must show the helpdesk link and no back link" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, clientListNotFound)
        val result = route(application, request).value
        val view = application.injector.instanceOf[ClientListNotFoundView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view()(request, messages(application)).toString
        contentAsString(result) must include("Client list not found - EU VAT - GOV.UK")
        contentAsString(result) must include("https://www.gov.uk/find-hmrc-contacts/technical-support-with-hmrc-online-services")
        contentAsString(result) must not include "govuk-back-link"
      }
    }
  }
}
