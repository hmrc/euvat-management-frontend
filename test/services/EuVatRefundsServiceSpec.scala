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
import models.responses.SingleMarketIndicator
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatest.concurrent.ScalaFutures
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class EuVatRefundsServiceSpec extends SpecBase with MockitoSugar with ScalaFutures {

  implicit val ec: ExecutionContext = ExecutionContext.global
  implicit val hc: HeaderCarrier = HeaderCarrier()

  val mockConnector: EuVatRefundsConnector = mock[EuVatRefundsConnector]
  val mockConfig: FrontendAppConfig = mock[FrontendAppConfig]
  val service = new EuVatRefundsService(mockConnector, mockConfig, mockSessionRepository)

  "EuVatRefundsService.getSingleMarketIndicator" - {
    val expected = SingleMarketIndicator(Some(1))

    "should retrieve existing single market indicator" in {
      when(mockConnector.getSingleMarketIndicator()(any()))
        .thenReturn(Future.successful(expected))

      val result = service.getSingleMarketIndicator()(any()).futureValue
      result mustEqual expected
    }

    "should propagate connector errors" in {
      when(mockConnector.getSingleMarketIndicator()(any()))
        .thenReturn(Future.failed(Exception("Connector error")))

      val result = the[Exception] thrownBy service.getSingleMarketIndicator()(any()).futureValue
      result.getMessage must include("Connector error")
    }
  }

}
