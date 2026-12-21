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

import controllers.actions.*
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.EuVatRefundsService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.agents.ClientListView
import config.FrontendAppConfig

import javax.inject.Inject
import scala.concurrent.ExecutionContext

class ClientListController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  val controllerComponents: MessagesControllerComponents,
  config: FrontendAppConfig,
  euVatRefundsService: EuVatRefundsService,
  view: ClientListView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(page: Int = 1): Action[AnyContent] = (identify andThen getData andThen requireData).async { implicit request =>
    val currentPage = page.max(1)
    val pageSize = config.agentClientListPageSize
    val start = (currentPage - 1) * pageSize

    euVatRefundsService.getAgentClientList(start, pageSize).map { clientList =>
      Ok(view(clientList, currentPage, pageSize))
    }
  }
}
