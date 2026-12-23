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

import config.FrontendAppConfig
import models.{ClaimWithActions, TraderPrivileges}
import models.responses.LatestApplication

import java.time.temporal.ChronoUnit
import java.time.{Clock, LocalDateTime}
import javax.inject.Inject

class ClaimActionServiceGuard @Inject()(config: FrontendAppConfig, clock: Clock) {

  def resolveActions(application: LatestApplication, traderPrivileges: TraderPrivileges): ClaimWithActions = {
    application.submissionStatus match {
      case Some("S") => resolveSubmittedClaimActions(application, traderPrivileges)
      case _ =>
        application.applicationStatus match {
          case Some("D") =>
            ClaimWithActions(application, actions = ("View", "Delete"), actionLinks = (config.updateClaimUrl, config.deleteClaimUrl))
          case Some("A") =>
            ClaimWithActions(application, actions = ("View", "Delete"), actionLinks = (config.updateAmendClaimUrl, config.deleteClaimUrl))
          case _ => if (traderPrivileges.isGBTraderWhoCanAmend || traderPrivileges.showCreateNew) {
            ClaimWithActions(application, actions = ("View", ""), actionLinks = (config.updateClaimUrl, ""))
          } else {
            ClaimWithActions(application = application)
          }
        }
    }
  }

  private def resolveSubmittedClaimActions(application: LatestApplication, traderPrivileges: TraderPrivileges) = {
    val exemptGBTraderWithValidRefundPeriod = traderPrivileges.isExemptGBTrader && isExpired(application)
    val singleMarketTraderWithValidRefundPeriod = traderPrivileges.isSingleMarketTrader && isExpired(application)
    
    if (exemptGBTraderWithValidRefundPeriod || singleMarketTraderWithValidRefundPeriod) {
      ClaimWithActions(application, actions = ("View", ""), actionLinks = (config.viewClaimUrlFor(application.applicationId), ""))
    } else {
      ClaimWithActions(application, actions = ("View", "Amend"), actionLinks = (config.viewClaimUrlFor(application.applicationId), config.amendClaimUrl))
    }
  }

  private def isExpired(application: LatestApplication) =
    !LocalDateTime.now(clock).minus(2, ChronoUnit.YEARS).isBefore(application.periodStartDate)
}
