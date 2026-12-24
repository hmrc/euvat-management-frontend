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
import connectors.EuVatRefundsConnector
import models.requests.LatestApplicationRequest
import models.responses.{AgentClient, AgentClientList, LatestApplicationResponse}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{mock, verify, when}
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import repositories.SessionRepository
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class EuVatRefundsServiceSpec extends AnyFreeSpec with Matchers with ScalaFutures {

  implicit val ec: ExecutionContext = ExecutionContext.global
  implicit val hc: HeaderCarrier = HeaderCarrier()

  private val mockConnector = mock(classOf[EuVatRefundsConnector])
  private val mockConfig = mock(classOf[FrontendAppConfig])
  private val mockSessionRepository = mock(classOf[SessionRepository])

  private val service = new EuVatRefundsService(mockConnector, mockConfig, mockSessionRepository)

  "EuVatRefundsService" - {

    "getLatestApplications" - {

      "must return the latest applications response from the connector" in {
        val request = mock(classOf[LatestApplicationRequest])
        val response = mock(classOf[LatestApplicationResponse])

        when(mockConnector.getLatestApplications(eqTo(request))(any[HeaderCarrier]))
          .thenReturn(Future.successful(response))

        val result = service.getLatestApplications(request).futureValue

        result mustBe response
        verify(mockConnector).getLatestApplications(eqTo(request))(any[HeaderCarrier])
      }
    }

    "getAgentClientList" - {

      "must return the agent client list from the connector" in {
        val start = 0
        val count = 10

        val response = AgentClientList(
          clients = List(
            AgentClient(
              clientName            = Some("Test Company"),
              vatRegistrationNumber = "123456789",
              clientReference       = Some("REF001")
            )
          ),
          totalCount = 1
        )

        when(mockConnector.getAgentClientList(eqTo(start), eqTo(count))(any[HeaderCarrier]))
          .thenReturn(Future.successful(response))

        val result = service.getAgentClientList(start, count).futureValue

        result mustBe response
        verify(mockConnector).getAgentClientList(eqTo(start), eqTo(count))(any[HeaderCarrier])
      }

      "must pass pagination parameters to the connector" in {
        val start = 20
        val count = 10
        val response = AgentClientList(Nil, 0)

        when(mockConnector.getAgentClientList(eqTo(start), eqTo(count))(any[HeaderCarrier]))
          .thenReturn(Future.successful(response))

        service.getAgentClientList(start, count).futureValue mustBe response

        verify(mockConnector).getAgentClientList(eqTo(start), eqTo(count))(any[HeaderCarrier])
      }
    }
  }
}
