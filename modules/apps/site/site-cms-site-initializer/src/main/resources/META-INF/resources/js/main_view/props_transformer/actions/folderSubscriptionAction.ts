/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {sub} from 'frontend-js-web';

import {getFormattedLabel} from '../../../common/utils/getFormattedText';
import {executeAsyncItemAction} from '../utils/executeAsyncItemAction';

export type FolderSubscriptionActionId = 'subscribe' | 'unsubscribe';

const SUCCESS_MESSAGES: Record<FolderSubscriptionActionId, string> = {
	subscribe: Liferay.Language.get('you-have-successfully-subscribed-to-x'),
	unsubscribe: Liferay.Language.get(
		'you-have-successfully-unsubscribed-from-x'
	),
};

export default function folderSubscriptionAction({
	actionId,
	folderTitle,
	refreshData,
	url,
}: {
	actionId: FolderSubscriptionActionId;
	folderTitle: string;
	refreshData: () => void;
	url: string;
}) {
	return executeAsyncItemAction({
		method: 'POST',
		refreshData,
		successMessage: sub(
			SUCCESS_MESSAGES[actionId],
			getFormattedLabel(folderTitle)
		),
		url,
	});
}
