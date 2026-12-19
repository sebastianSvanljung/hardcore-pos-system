export default {
    testEnviornment: 'jsdom',
    transform: {
        '^.+\\.(ts|tsx)$': [
            '@swc/jest',
            {
                jsc: {
                    parser: { syntax: 'typescript', tsx: true },
                    transform: { react: { runtime: 'automatic'} },

                },
            },
        ],
    },
}