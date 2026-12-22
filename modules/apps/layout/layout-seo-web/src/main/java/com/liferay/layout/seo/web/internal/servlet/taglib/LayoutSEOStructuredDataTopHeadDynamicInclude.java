/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.web.internal.servlet.taglib;

import com.liferay.document.library.helper.DLURLHelper;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.field.type.DateInfoFieldType;
import com.liferay.info.field.type.FileInfoFieldType;
import com.liferay.info.field.type.HTMLInfoFieldType;
import com.liferay.info.field.type.ImageInfoFieldType;
import com.liferay.info.item.InfoItemDetails;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFieldValuesProvider;
import com.liferay.info.type.KeyLocalizedLabelPair;
import com.liferay.info.type.WebImage;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataProperty;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataType;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataTypeRegistry;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.servlet.taglib.BaseDynamicInclude;
import com.liferay.portal.kernel.servlet.taglib.DynamicInclude;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HtmlParserUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import java.util.Collection;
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

	private String _getAbsoluteURL(ThemeDisplay themeDisplay, String url) {
		if (url.startsWith("http")) {
			return url;
		}

		return themeDisplay.getPortalURL() + url;
	}

	private Object _getAllowedValue(
		LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty,
		Object value) {

		List<String> allowedValues =
			layoutSEOStructuredDataProperty.getAllowedValues();

		if (allowedValues.isEmpty() || (value == null)) {
			return value;
		}

		String chars = StringUtil.extractChars(String.valueOf(value));

		for (String allowedValue : allowedValues) {
			if (StringUtil.equalsIgnoreCase(
					StringUtil.extractChars(allowedValue), chars)) {

				return allowedValue;
			}
		}

		if (_log.isDebugEnabled()) {
			_log.debug(
				StringBundler.concat(
					"Skipping property ",
					layoutSEOStructuredDataProperty.getName(), " with value ",
					value, " that is not allowed"));
		}

		return null;
	}

	private String _getDateTime(
		String infoFieldName,
		LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
		LocalDateTime localDateTime, ThemeDisplay themeDisplay) {

		String timeZoneId = layoutSEOStructuredDataProvider.getTimeZoneId(
			themeDisplay.getPlid(), infoFieldName, themeDisplay.getUser());

		if (timeZoneId == null) {
			return null;
		}

		ZonedDateTime zonedDateTime = localDateTime.atZone(
			ZoneId.of(timeZoneId));

		return _toDateString(Date.from(zonedDateTime.toInstant()));
	}

	private Object _getFieldValue(
			String infoFieldName, InfoItemFieldValues infoItemFieldValues,
			LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
			String name, ThemeDisplay themeDisplay, String type)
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

		InfoField<?> infoField = infoFieldValue.getInfoField();

		if (infoField.getInfoFieldType() instanceof HTMLInfoFieldType) {
			if (Objects.equals(name, "description") &&
				Objects.equals(type, "JobPosting")) {

				return _getString(value);
			}

			return _getString(
				HtmlParserUtil.extractText(String.valueOf(value)));
		}

		if (infoField.getInfoFieldType() instanceof FileInfoFieldType ||
			infoField.getInfoFieldType() instanceof ImageInfoFieldType) {

			if (value instanceof WebImage) {
				WebImage webImage = (WebImage)value;

				return _getAbsoluteURL(themeDisplay, webImage.getURL());
			}

			long fileEntryId = GetterUtil.getLong(value);

			if (fileEntryId == 0) {
				return null;
			}

			FileEntry fileEntry = _dlAppLocalService.fetchFileEntry(
				fileEntryId);

			if (fileEntry == null) {
				if (_log.isDebugEnabled()) {
					_log.debug(
						StringBundler.concat(
							"Skipping property ", name,
							" mapped to missing file entry ", fileEntryId));
				}

				return null;
			}

			return _getAbsoluteURL(
				themeDisplay,
				_dlURLHelper.getPreviewURL(
					fileEntry, fileEntry.getFileVersion(), themeDisplay,
					StringPool.BLANK));
		}

		if (value instanceof Collection) {
			JSONArray jsonArray = JSONUtil.toJSONArray(
				(Collection<?>)value, this::_getValue);

			if (jsonArray.length() == 0) {
				return null;
			}

			if (jsonArray.length() == 1) {
				return jsonArray.get(0);
			}

			return jsonArray;
		}

		if ((value instanceof Date) &&
			(infoField.getInfoFieldType() instanceof DateInfoFieldType)) {

			Date date = (Date)value;

			return String.valueOf(
				LocalDate.ofInstant(date.toInstant(), ZoneOffset.UTC));
		}

		if (value instanceof LocalDateTime) {
			String dateTime = _getDateTime(
				infoFieldName, layoutSEOStructuredDataProvider,
				(LocalDateTime)value, themeDisplay);

			if (dateTime != null) {
				return dateTime;
			}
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
			layoutSEOStructuredDataProvider,
			dataJSONObject.getJSONArray("structuredDataProperties"),
			themeDisplay, layoutSEOStructuredDataType.getName());
		_putSystemProperties(
			httpServletRequest, infoItemFieldValues, structuredDataJSONObject,
			layoutSEOStructuredDataType.getLayoutSEOStructuredDataProperties(),
			layoutSEOStructuredDataProvider, themeDisplay);

		return structuredDataJSONObject;
	}

	private Object _getSystemPropertyValue(
		HttpServletRequest httpServletRequest,
		InfoItemFieldValues infoItemFieldValues,
		LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty,
		LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
		ThemeDisplay themeDisplay) {

		String name = layoutSEOStructuredDataProperty.getName();

		if (Objects.equals(name, "author")) {
			String author = _getString(
				_getSystemValue("author", infoItemFieldValues));

			if (author == null) {
				return null;
			}

			return JSONUtil.put(
				"@type", layoutSEOStructuredDataProperty.getType()
			).put(
				"name", author
			);
		}

		if (Objects.equals(name, "dateModified")) {
			Object modifiedDate = _getSystemValue(
				"modifiedDate", infoItemFieldValues);

			if (modifiedDate instanceof Date) {
				return _toDateString((Date)modifiedDate);
			}

			return null;
		}

		if (Objects.equals(name, "datePublished")) {
			Object displayDate = _getSystemValue(
				"displayDate", infoItemFieldValues);

			if (displayDate instanceof Date) {
				return _toDateString((Date)displayDate);
			}

			if (displayDate instanceof LocalDateTime) {
				String dateTime = _getDateTime(
					"displayDate", layoutSEOStructuredDataProvider,
					(LocalDateTime)displayDate, themeDisplay);

				if (dateTime != null) {
					return dateTime;
				}
			}

			Object createDate = _getSystemValue(
				"createDate", infoItemFieldValues);

			if (createDate instanceof Date) {
				return _toDateString((Date)createDate);
			}

			return null;
		}

		if (Objects.equals(name, "inLanguage")) {
			return LocaleUtil.toW3cLanguageId(themeDisplay.getLocale());
		}

		if (Objects.equals(name, "url")) {
			try {
				return _portal.getCanonicalURL(
					_portal.getCurrentCompleteURL(httpServletRequest),
					themeDisplay, themeDisplay.getLayout(), false, false);
			}
			catch (Exception exception) {
				if (_log.isDebugEnabled()) {
					_log.debug(exception);
				}

				return null;
			}
		}

		return null;
	}

	private Object _getSystemValue(
		String infoFieldName, InfoItemFieldValues infoItemFieldValues) {

		InfoFieldValue<Object> infoFieldValue =
			infoItemFieldValues.getInfoFieldValue(infoFieldName);

		if (infoFieldValue == null) {
			return null;
		}

		return infoFieldValue.getValue();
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
			LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
			JSONArray structuredDataPropertiesJSONArray,
			ThemeDisplay themeDisplay, String type)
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
					layoutSEOStructuredDataProvider,
					structuredDataPropertyJSONObject.getJSONArray(
						"structuredDataProperties"),
					themeDisplay, layoutSEOStructuredDataProperty.getType());

				if (childJSONObject.length() > 1) {
					jsonObject.put(name, childJSONObject);
				}
			}
			else if (structuredDataPropertyJSONObject.has("value")) {
				jsonObject.put(
					name,
					_getAllowedValue(
						layoutSEOStructuredDataProperty,
						_getString(
							structuredDataPropertyJSONObject.getString(
								"value"))));
			}
			else {
				jsonObject.put(
					name,
					_getAllowedValue(
						layoutSEOStructuredDataProperty,
						_getFieldValue(
							structuredDataPropertyJSONObject.getString(
								"fieldKey"),
							infoItemFieldValues,
							layoutSEOStructuredDataProvider, name, themeDisplay,
							type)));
			}
		}
	}

	private void _putSystemProperties(
		HttpServletRequest httpServletRequest,
		InfoItemFieldValues infoItemFieldValues, JSONObject jsonObject,
		List<LayoutSEOStructuredDataProperty> layoutSEOStructuredDataProperties,
		LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
		ThemeDisplay themeDisplay) {

		for (LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty :
				layoutSEOStructuredDataProperties) {

			if (!layoutSEOStructuredDataProperty.isSystem()) {
				continue;
			}

			jsonObject.put(
				layoutSEOStructuredDataProperty.getName(),
				_getSystemPropertyValue(
					httpServletRequest, infoItemFieldValues,
					layoutSEOStructuredDataProperty,
					layoutSEOStructuredDataProvider, themeDisplay));
		}
	}

	private String _toDateString(Date date) {
		Instant instant = date.toInstant();

		return String.valueOf(instant.truncatedTo(ChronoUnit.SECONDS));
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutSEOStructuredDataTopHeadDynamicInclude.class);

	@Reference
	private DLAppLocalService _dlAppLocalService;

	@Reference
	private DLURLHelper _dlURLHelper;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private LayoutSEOStructuredDataTypeRegistry
		_layoutSEOStructuredDataTypeRegistry;

	@Reference
	private Portal _portal;

	private ServiceTrackerMap<String, LayoutSEOStructuredDataProvider>
		_serviceTrackerMap;

}