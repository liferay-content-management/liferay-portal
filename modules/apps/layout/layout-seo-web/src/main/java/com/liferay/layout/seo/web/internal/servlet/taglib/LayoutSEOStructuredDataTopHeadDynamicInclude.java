/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.web.internal.servlet.taglib;

import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.info.item.InfoItemDetails;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFieldValuesProvider;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataJSONObjectMapper;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.servlet.taglib.BaseDynamicInclude;
import com.liferay.portal.kernel.servlet.taglib.DynamicInclude;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mikel Lorza
 */
@Component(
	property = "dynamic.include.key=/html/common/themes/top_head.jsp#pre",
	service = DynamicInclude.class
)
public class LayoutSEOStructuredDataTopHeadDynamicInclude
	extends BaseDynamicInclude {

	@Override
	public void include(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, String key)
		throws IOException {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (!FeatureFlagManagerUtil.isEnabled(
				themeDisplay.getCompanyId(), "LPD-114736")) {

			return;
		}

		Layout layout = themeDisplay.getLayout();

		if (!layout.isTypeAssetDisplay() || layout.isDraftLayout()) {
			return;
		}

		JSONObject structuredDataJSONObject = null;

		try {
			structuredDataJSONObject = _getStructuredDataJSONObject(
				httpServletRequest, themeDisplay);
		}
		catch (Exception exception) {
			_log.error(exception);
		}

		if (structuredDataJSONObject == null) {
			return;
		}

		PrintWriter printWriter = httpServletResponse.getWriter();

		printWriter.print("<script type=\"application/ld+json\">");
		printWriter.print(structuredDataJSONObject.toString());
		printWriter.print("</script>");
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
			bundleContext, LayoutSEOStructuredDataProvider.class,
			"model.class.name");
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerMap.close();
	}

	private JSONObject _getStructuredDataJSONObject(
			HttpServletRequest httpServletRequest, ThemeDisplay themeDisplay)
		throws Exception {

		Object infoItem = httpServletRequest.getAttribute(
			InfoDisplayWebKeys.INFO_ITEM);
		InfoItemDetails infoItemDetails =
			(InfoItemDetails)httpServletRequest.getAttribute(
				InfoDisplayWebKeys.INFO_ITEM_DETAILS);

		if ((infoItem == null) || (infoItemDetails == null)) {
			return null;
		}

		LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider =
			_serviceTrackerMap.getService(Layout.class.getName());

		if (layoutSEOStructuredDataProvider == null) {
			return null;
		}

		LayoutSEOStructuredData layoutSEOStructuredData =
			layoutSEOStructuredDataProvider.getLayoutSEOStructuredData(
				themeDisplay.getPlid());

		if ((layoutSEOStructuredData == null) ||
			!layoutSEOStructuredData.isEnabled()) {

			return null;
		}

		InfoItemFieldValuesProvider<Object> infoItemFieldValuesProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFieldValuesProvider.class,
				infoItemDetails.getClassName());

		if (infoItemFieldValuesProvider == null) {
			return null;
		}

		String canonicalURL = null;

		try {
			canonicalURL = _portal.getCanonicalURL(
				_portal.getCurrentCompleteURL(httpServletRequest), themeDisplay,
				themeDisplay.getLayout(), false, false);
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}
		}

		return _layoutSEOStructuredDataJSONObjectMapper.toJSONObject(
			themeDisplay.getPlid(), layoutSEOStructuredData.getData(),
			infoItemFieldValuesProvider.getInfoItemFieldValues(infoItem),
			layoutSEOStructuredDataProvider, themeDisplay.getLocale(),
			themeDisplay, canonicalURL);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutSEOStructuredDataTopHeadDynamicInclude.class);

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private LayoutSEOStructuredDataJSONObjectMapper
		_layoutSEOStructuredDataJSONObjectMapper;

	@Reference
	private Portal _portal;

	private ServiceTrackerMap<String, LayoutSEOStructuredDataProvider>
		_serviceTrackerMap;

}