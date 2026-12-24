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
import models.responses.{AgentClient, AgentClientList}
import org.mockito.ArgumentMatchers.{any, anyInt, eq as eqTo}
import org.mockito.Mockito.{reset, verify, when}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.EuVatRefundsService
import views.html.agents.ClientListView

import scala.concurrent.Future

class ClientListControllerSpec extends SpecBase {

  private val clientList = AgentClientList(
    clients = List(
      AgentClient(Some("Test Company"), "123456789", Some("REF001")),
      AgentClient(Some("Another Company"), "987654321", None)
    ),
    totalCount = 2
  )

  "ClientList Controller" - {

    "must return OK and the correct view for a GET" in {
      reset(mockEuVatRefundsService)

      when(mockEuVatRefundsService.getAgentClientList(anyInt(), anyInt())(any()))
        .thenReturn(Future.successful(clientList))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, controllers.agents.routes.ClientListController.onPageLoad(1).url)
        val result = route(application, request).value
        val view = application.injector.instanceOf[ClientListView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(clientList, 1, 10)(request, messages(application)).toString

        verify(mockEuVatRefundsService).getAgentClientList(eqTo(0), eqTo(10))(any)
      }
    }

    "must retrieve the correct clients for page 2" in {
      reset(mockEuVatRefundsService)

      when(mockEuVatRefundsService.getAgentClientList(anyInt(), anyInt())(any))
        .thenReturn(Future.successful(clientList))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .build()

      running(application) {
        val request = FakeRequest(GET, controllers.agents.routes.ClientListController.onPageLoad(2).url)
        val result = route(application, request).value

        status(result) mustEqual OK
        verify(mockEuVatRefundsService).getAgentClientList(eqTo(10), eqTo(10))(any)
      }
    }
  }
}
