/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.web.internal.portlet.action;

import com.liferay.layout.admin.constants.LayoutAdminPortletKeys;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.service.LayoutSEOStructuredDataLocalService;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContextFactory;
import com.liferay.portal.kernel.servlet.MultiSessionMessages;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mikel Lorza
 */
@Component(
	property = {
		"jakarta.portlet.name=" + LayoutAdminPortletKeys.GROUP_PAGES,
		"mvc.command.name=/layout/reset_display_page_structured_data"
	},
	service = MVCActionCommand.class
)
public class ResetDisplayPageStructuredDataMVCActionCommand
	extends BaseMVCActionCommand {

	@Override
	protected void doProcessAction(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		_deleteLayoutSEOStructuredData(actionRequest);

		MultiSessionMessages.add(
			actionRequest,
			ParamUtil.getString(actionRequest, "portletResource") +
				"layoutUpdated");

		actionRequest.setAttribute(
			WebKeys.REDIRECT, ParamUtil.getString(actionRequest, "redirect"));
	}

	private void _deleteLayoutSEOStructuredData(ActionRequest actionRequest)
		throws Exception {

		ThemeDisplay themeDisplay = (ThemeDisplay)actionRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		if (!FeatureFlagManagerUtil.isEnabled(
				themeDisplay.getCompanyId(), "LPD-114736")) {

			throw new UnsupportedOperationException();
		}

		Layout layout = _layoutLocalService.getLayout(
			ParamUtil.getLong(actionRequest, "groupId"),
			ParamUtil.getBoolean(actionRequest, "privateLayout"),
			ParamUtil.getLong(actionRequest, "layoutId"));

		Layout draftLayout = layout;

		if (layout.isDraftLayout()) {
			layout = _layoutLocalService.getLayout(layout.getClassPK());
		}
		else {
			draftLayout = layout.fetchDraftLayout();
		}

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(layout.getPlid());

		if (layoutPageTemplateEntry == null) {
			throw new UnsupportedOperationException();
		}

		_layoutPageTemplateEntryModelResourcePermission.check(
			themeDisplay.getPermissionChecker(), layoutPageTemplateEntry,
			ActionKeys.UPDATE);

		LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider =
			_layoutSEOStructuredDataProviderSnapshot.get();

		if ((layoutSEOStructuredDataProvider == null) ||
			!layoutSEOStructuredDataProvider.isSupported(layout.getPlid())) {

			throw new UnsupportedOperationException();
		}

		_layoutSEOStructuredDataLocalService.deleteLayoutSEOStructuredData(
			draftLayout.getCompanyId(), _portal.getClassNameId(Layout.class),
			draftLayout.getPlid());

		_layoutLocalService.updateStatus(
			themeDisplay.getUserId(), draftLayout.getPlid(),
			WorkflowConstants.STATUS_DRAFT,
			ServiceContextFactory.getInstance(actionRequest));
	}

	private static final Snapshot<LayoutSEOStructuredDataProvider>
		_layoutSEOStructuredDataProviderSnapshot = new Snapshot<>(
			ResetDisplayPageStructuredDataMVCActionCommand.class,
			LayoutSEOStructuredDataProvider.class,
			"(model.class.name=com.liferay.portal.kernel.model.Layout)", true);

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Reference(
		target = "(model.class.name=com.liferay.layout.page.template.model.LayoutPageTemplateEntry)"
	)
	private ModelResourcePermission<LayoutPageTemplateEntry>
		_layoutPageTemplateEntryModelResourcePermission;

	@Reference
	private LayoutSEOStructuredDataLocalService
		_layoutSEOStructuredDataLocalService;

	@Reference
	private Portal _portal;

}