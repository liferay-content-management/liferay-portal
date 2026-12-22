/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.web.internal.servlet.taglib;

import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.item.InfoItemDetails;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFieldValuesProvider;
import com.liferay.info.type.KeyLocalizedLabelPair;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataProperty;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataType;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataTypeRegistry;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.servlet.taglib.BaseDynamicInclude;
import com.liferay.portal.kernel.servlet.taglib.DynamicInclude;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import java.util.Date;
import java.util.List;
import java.util.Objects;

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

	private Object _getFieldValue(
			String infoFieldName, InfoItemFieldValues infoItemFieldValues,
			String name, ThemeDisplay themeDisplay)
		throws Exception {

		InfoFieldValue<Object> infoFieldValue =
			infoItemFieldValues.getInfoFieldValue(infoFieldName);

		if (infoFieldValue == null) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					StringBundler.concat(
						"Skipping property ", name, " mapped to missing field ",
						infoFieldName));
			}

			return null;
		}

		Object value = infoFieldValue.getValue(themeDisplay.getLocale());

		if (value == null) {
			return null;
		}

		return _getValue(value);
	}

	private LayoutSEOStructuredDataProperty _getLayoutSEOStructuredDataProperty(
		List<LayoutSEOStructuredDataProperty> layoutSEOStructuredDataProperties,
		String name) {

		for (LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty :
				layoutSEOStructuredDataProperties) {

			if (Objects.equals(
					layoutSEOStructuredDataProperty.getName(), name)) {

				return layoutSEOStructuredDataProperty;
			}
		}

		return null;
	}

	private String _getString(Object value) {
		if (value == null) {
			return null;
		}

		String string = String.valueOf(value);

		if (Validator.isBlank(string)) {
			return null;
		}

		return string;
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

		JSONObject dataJSONObject = _jsonFactory.createJSONObject(
			layoutSEOStructuredData.getData());

		LayoutSEOStructuredDataType layoutSEOStructuredDataType =
			_layoutSEOStructuredDataTypeRegistry.getLayoutSEOStructuredDataType(
				dataJSONObject.getString("type"));

		if (layoutSEOStructuredDataType == null) {
			return null;
		}

		InfoItemFieldValuesProvider<Object> infoItemFieldValuesProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFieldValuesProvider.class,
				infoItemDetails.getClassName());

		if (infoItemFieldValuesProvider == null) {
			return null;
		}

		InfoItemFieldValues infoItemFieldValues =
			infoItemFieldValuesProvider.getInfoItemFieldValues(infoItem);

		JSONObject structuredDataJSONObject = JSONUtil.put(
			"@context", "https://schema.org"
		).put(
			"@type", layoutSEOStructuredDataType.getName()
		);

		_putProperties(
			infoItemFieldValues, structuredDataJSONObject,
			layoutSEOStructuredDataType.getLayoutSEOStructuredDataProperties(),
			dataJSONObject.getJSONArray("structuredDataProperties"),
			themeDisplay);

		return structuredDataJSONObject;
	}

	private Object _getValue(Object value) {
		if (value instanceof Boolean || value instanceof Number) {
			return value;
		}

		if (value instanceof Date) {
			return _toDateString((Date)value);
		}

		if (value instanceof KeyLocalizedLabelPair) {
			KeyLocalizedLabelPair keyLocalizedLabelPair =
				(KeyLocalizedLabelPair)value;

			return _getString(keyLocalizedLabelPair.getKey());
		}

		if (value instanceof LocalDate) {
			return String.valueOf(value);
		}

		if (value instanceof LocalDateTime) {
			LocalDateTime localDateTime = (LocalDateTime)value;

			return DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(
				localDateTime.truncatedTo(ChronoUnit.SECONDS));
		}

		return _getString(value);
	}

	private void _putProperties(
			InfoItemFieldValues infoItemFieldValues, JSONObject jsonObject,
			List<LayoutSEOStructuredDataProperty>
				layoutSEOStructuredDataProperties,
			JSONArray structuredDataPropertiesJSONArray,
			ThemeDisplay themeDisplay)
		throws Exception {

		if (structuredDataPropertiesJSONArray == null) {
			return;
		}

		for (int i = 0; i < structuredDataPropertiesJSONArray.length(); i++) {
			JSONObject structuredDataPropertyJSONObject =
				structuredDataPropertiesJSONArray.getJSONObject(i);

			String name = structuredDataPropertyJSONObject.getString("name");

			LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty =
				_getLayoutSEOStructuredDataProperty(
					layoutSEOStructuredDataProperties, name);

			if ((layoutSEOStructuredDataProperty == null) ||
				layoutSEOStructuredDataProperty.isSystem()) {

				if (_log.isDebugEnabled()) {
					_log.debug("Skipping invalid property " + name);
				}

				continue;
			}

			if (structuredDataPropertyJSONObject.has(
					"structuredDataProperties")) {

				JSONObject childJSONObject = JSONUtil.put(
					"@type", layoutSEOStructuredDataProperty.getType());

				_putProperties(
					infoItemFieldValues, childJSONObject,
					layoutSEOStructuredDataProperty.
						getLayoutSEOStructuredDataProperties(),
					structuredDataPropertyJSONObject.getJSONArray(
						"structuredDataProperties"),
					themeDisplay);

				if (childJSONObject.length() > 1) {
					jsonObject.put(name, childJSONObject);
				}
			}
			else if (structuredDataPropertyJSONObject.has("value")) {
				jsonObject.put(
					name,
					_getString(
						structuredDataPropertyJSONObject.getString("value")));
			}
			else {
				jsonObject.put(
					name,
					_getFieldValue(
						structuredDataPropertyJSONObject.getString("fieldKey"),
						infoItemFieldValues, name, themeDisplay));
			}
		}
	}

	private String _toDateString(Date date) {
		Instant instant = date.toInstant();

		return String.valueOf(instant.truncatedTo(ChronoUnit.SECONDS));
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutSEOStructuredDataTopHeadDynamicInclude.class);

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private LayoutSEOStructuredDataTypeRegistry
		_layoutSEOStructuredDataTypeRegistry;

	private ServiceTrackerMap<String, LayoutSEOStructuredDataProvider>
		_serviceTrackerMap;

}