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

import config.FrontendAppConfig
import controllers.ClaimActionServiceGuard
import controllers.actions.*
import models.TraderPrivileges
import models.requests.LatestApplicationRequest
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.EuVatRefundsService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.ManageEuvatClaimView

import javax.inject.Inject
import scala.concurrent.ExecutionContext

// TODO - replace with agents landing controller
class ManageEuvatClaimController @Inject()(
                                            override val messagesApi: MessagesApi,
                                            identify: IdentifierAction,
                                            getData: DataRetrievalAction,
                                            appConfig: FrontendAppConfig,
                                            sessionRepository: SessionRepository,
                                            val controllerComponents: MessagesControllerComponents,
                                            service: EuVatRefundsService,
                                            claimActionServiceGuard: ClaimActionServiceGuard,
                                            view: ManageEuvatClaimView
                                          )(using ExecutionContext)
  extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(clientVrn: String): Action[AnyContent] = (identify andThen getData).async { implicit request =>
    val eventualResult = for {
      singleMarketIndicator <- service.getSingleMarketIndicator()
      latestResp <- service.getLatestApplications(buildAppRequest(clientVrn))
    } yield {
      val isSingleMarketTrader = singleMarketIndicator.singleMarketIndicator.contains(1)
      val isGBTraderWhoCanAmend = appConfig.canAmendVrns.contains(clientVrn)
      val showCreateNew = appConfig.canCreateVrns.contains(clientVrn)
      val isExemptGBTrader = isGBTraderWhoCanAmend || showCreateNew
      val traderPrivileges = TraderPrivileges(isExemptGBTrader, isGBTraderWhoCanAmend, showCreateNew, isSingleMarketTrader)
      val claimsWithActions = claimActionServiceGuard.resolveActions(latestResp.applications, traderPrivileges)
      Ok(view(appConfig, claimsWithActions))
    }
      
    eventualResult.recover { case e =>
      logger.error("Failed to retrieve data from backend", e)
      Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
    }
  }

  private def buildAppRequest(userId: String): LatestApplicationRequest = {
    LatestApplicationRequest(
      applicantVatRegNumber = userId,
      refundingCountry      = None,
      startDate             = None,
      endDate               = None,
      representativeId      = None, // For agents - agents vrn
      orderBy               = None,
      sortOrder             = None,
      startAt               = None,
      maxNumber             = 1000
    )
  }

}
