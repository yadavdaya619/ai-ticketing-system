'use strict';

const path = require('path');
const { VueLoaderPlugin } = require('vue-loader');
const MiniCssExtractPlugin = require('mini-css-extract-plugin');
const TSConfigPathsPlugin = require('tsconfig-paths-webpack-plugin');
const CopyWebpackPlugin = require('copy-webpack-plugin');
const { CleanWebpackPlugin } = require('clean-webpack-plugin');
const ESLintPlugin = require('eslint-webpack-plugin');

const SOURCE_ROOT = __dirname + '/src/main/webpack';

const resolve = {
    extensions: ['.js', '.ts', '.vue'],
    plugins: [new TSConfigPathsPlugin({
        configFile: './tsconfig.json'
    })]
};

module.exports = {
    resolve: resolve,
    entry: {
        site: SOURCE_ROOT + '/site/main.ts',
        ticketing: SOURCE_ROOT + '/ticketing/main.ts'
    },
    output: {
        filename: (chunkData) => {
            if (chunkData.chunk.name === 'dependencies') { return 'clientlib-dependencies/[name].js'; }
            if (chunkData.chunk.name === 'ticketing')    { return 'clientlib-ticketing/[name].js'; }
            return 'clientlib-site/[name].js';
        },
        path: path.resolve(__dirname, 'dist')
    },
    module: {
        rules: [
            {
                test: /\.vue$/,
                loader: 'vue-loader'
            },
            {
                test: /\.tsx?$/,
                exclude: [/node_modules/, /src[\\/]test/],
                use: [
                    {
                        loader: 'ts-loader',
                        options: { appendTsSuffixTo: [/\.vue$/] }
                    },
                    {
                        loader: 'glob-import-loader',
                        options: { resolve: resolve }
                    }
                ]
            },
            {
                test: /\.(scss|css)$/,
                use: [
                    MiniCssExtractPlugin.loader,
                    {
                        loader: 'css-loader',
                        options: { url: false }
                    },
                    { loader: 'postcss-loader' },
                    { loader: 'sass-loader' },
                    {
                        loader: 'glob-import-loader',
                        options: { resolve: resolve }
                    }
                ]
            }
        ]
    },
    plugins: [
        new VueLoaderPlugin(),
        new CleanWebpackPlugin(),
        new ESLintPlugin({
            extensions: ['js', 'ts', 'tsx'],
            exclude: ['node_modules', 'ticketing']
        }),
        new MiniCssExtractPlugin({
            filename: (pathData) => {
                if (pathData.chunk.name === 'ticketing') { return 'clientlib-ticketing/[name].css'; }
                return 'clientlib-[name]/[name].css';
            }
        }),
        new CopyWebpackPlugin({
            patterns: [
                { from: path.resolve(__dirname, SOURCE_ROOT + '/resources'), to: './clientlib-site/' }
            ]
        })
    ],
    stats: {
        assetsSort: 'chunks',
        builtAt: true,
        children: false,
        chunkGroups: true,
        chunkOrigins: true,
        colors: false,
        errors: true,
        errorDetails: true,
        env: true,
        modules: false,
        performance: true,
        providedExports: false,
        source: false,
        warnings: true
    }
};
