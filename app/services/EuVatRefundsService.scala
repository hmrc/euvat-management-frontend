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
import models.responses.{AgentClientList, LatestApplicationResponse}
import play.api.Logging
import repositories.SessionRepository
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class EuVatRefundsService @Inject() (euVatRefundsConnector: EuVatRefundsConnector, config: FrontendAppConfig, sessionRepository: SessionRepository)(
  implicit ec: ExecutionContext
) extends Logging {
  def getLatestApplications(latestApplicationRequest: LatestApplicationRequest)(implicit hc: HeaderCarrier): Future[LatestApplicationResponse] = {
    euVatRefundsConnector.getLatestApplications(latestApplicationRequest)
  }

  def getAgentClientList(start: Int, count: Int)(implicit hc: HeaderCarrier): Future[AgentClientList] = {
    euVatRefundsConnector.getAgentClientList(start, count)
  }
}
